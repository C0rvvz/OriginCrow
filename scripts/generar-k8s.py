import yaml, re, os
d = yaml.safe_load(open('docker-compose.yml'))['services']
NS = 'origin-crow'
OUT = 'k8s'  # ejecutar desde la raíz del repo: python scripts/generar-k8s.py
PUERTOS = {'config-service': 8888, 'auth-service': 8081, 'catalog-service': 8082, 'garment-service': 8083, 'qr-service': 8084,
           'production-service': 8085, 'inventory-service': 8086, 'sales-service': 8087, 'report-service': 8088, 'api-gateway': 8080}
ESCALA = {'api-gateway': (2, 4), 'sales-service': (2, 4), 'qr-service': (2, 4), 'catalog-service': (1, 3)}
docs = {}

def env_de(nombre):
    out = []
    for k, v in (d[nombre].get('environment') or {}).items():
        v = str(v)
        m = re.fullmatch(r'\$\{([A-Z0-9_]+)(:-[^}]*|:\?[^}]*)?\}', v)
        if m:
            opc = bool(m.group(2) and m.group(2).startswith(':-'))
            ref = {'name': 'origin-secretos', 'key': m.group(1)}
            if opc: ref['optional'] = True
            out.append({'name': k, 'valueFrom': {'secretKeyRef': ref}})
        else:
            assert '${' not in v, (nombre, k, v)
            out.append({'name': k, 'value': v})
    return out

SEG_POD = {'runAsNonRoot': True, 'runAsUser': 10001, 'runAsGroup': 10001, 'fsGroup': 10001, 'seccompProfile': {'type': 'RuntimeDefault'}}
SEG_CONT = {'allowPrivilegeEscalation': False, 'readOnlyRootFilesystem': True, 'capabilities': {'drop': ['ALL']}}

def despliegue(nombre, puerto, imagen, capa, env, replicas=1, salud=None, volumenes=None, montajes=None, mem=('320Mi', '768Mi')):
    sonda = {'httpGet': {'path': salud, 'port': puerto}} if salud else {'tcpSocket': {'port': puerto}}
    cont = {'name': nombre, 'image': imagen, 'imagePullPolicy': 'IfNotPresent', 'ports': [{'containerPort': puerto, 'name': 'http'}],
            'env': env, 'securityContext': SEG_CONT,
            'resources': {'requests': {'cpu': '100m', 'memory': mem[0]}, 'limits': {'cpu': '1', 'memory': mem[1]}},
            'startupProbe': {**sonda, 'periodSeconds': 5, 'failureThreshold': 60},
            'readinessProbe': {**sonda, 'periodSeconds': 10}, 'livenessProbe': {**sonda, 'periodSeconds': 20, 'failureThreshold': 3},
            'volumeMounts': [{'name': 'tmp', 'mountPath': '/tmp'}] + (montajes or [])}
    return {'apiVersion': 'apps/v1', 'kind': 'Deployment', 'metadata': {'name': nombre, 'namespace': NS, 'labels': {'app': nombre, 'capa': capa}},
            'spec': {'replicas': replicas, 'selector': {'matchLabels': {'app': nombre}},
                     'template': {'metadata': {'labels': {'app': nombre, 'capa': capa}},
                                  'spec': {'automountServiceAccountToken': False, 'securityContext': SEG_POD, 'containers': [cont],
                                           'affinity': {'podAntiAffinity': {'preferredDuringSchedulingIgnoredDuringExecution': [{'weight': 100, 'podAffinityTerm': {'labelSelector': {'matchLabels': {'app': nombre}}, 'topologyKey': 'kubernetes.io/hostname'}}]}},
                                           'volumes': [{'name': 'tmp', 'emptyDir': {}}] + (volumenes or [])}}}}

def servicio(nombre, puerto, capa):
    return {'apiVersion': 'v1', 'kind': 'Service', 'metadata': {'name': nombre, 'namespace': NS, 'labels': {'app': nombre, 'capa': capa}},
            'spec': {'type': 'ClusterIP', 'selector': {'app': nombre}, 'ports': [{'name': 'http', 'port': puerto, 'targetPort': puerto}]}}

def hpa(nombre, mn, mx):
    return {'apiVersion': 'autoscaling/v2', 'kind': 'HorizontalPodAutoscaler', 'metadata': {'name': nombre, 'namespace': NS},
            'spec': {'scaleTargetRef': {'apiVersion': 'apps/v1', 'kind': 'Deployment', 'name': nombre}, 'minReplicas': mn, 'maxReplicas': mx,
                     'metrics': [{'type': 'Resource', 'resource': {'name': 'cpu', 'target': {'type': 'Utilization', 'averageUtilization': 70}}}]}}

# ---------- base ----------
docs['00-namespace.yaml'] = [{'apiVersion': 'v1', 'kind': 'Namespace', 'metadata': {'name': NS, 'labels': {
    'pod-security.kubernetes.io/enforce': 'restricted', 'pod-security.kubernetes.io/warn': 'restricted'}}}]

# ---------- MySQL ----------
docs['10-mysql.yaml'] = [
    {'apiVersion': 'v1', 'kind': 'ConfigMap', 'metadata': {'name': 'mysql-init', 'namespace': NS},
     'data': {'init.sh': open('database/init.sh').read()}},
    {'apiVersion': 'apps/v1', 'kind': 'StatefulSet', 'metadata': {'name': 'mysql', 'namespace': NS, 'labels': {'app': 'mysql', 'capa': 'datos'}},
     'spec': {'serviceName': 'mysql', 'replicas': 1, 'selector': {'matchLabels': {'app': 'mysql'}},
              'template': {'metadata': {'labels': {'app': 'mysql', 'capa': 'datos'}},
                           'spec': {'automountServiceAccountToken': False,
                                    'securityContext': {'runAsNonRoot': True, 'runAsUser': 999, 'runAsGroup': 999, 'fsGroup': 999, 'seccompProfile': {'type': 'RuntimeDefault'}},
                                    'containers': [{'name': 'mysql', 'image': 'mysql:8.0', 'ports': [{'containerPort': 3306, 'name': 'mysql'}],
                                                    'env': env_de('mysql'),
                                                    'securityContext': {'allowPrivilegeEscalation': False, 'readOnlyRootFilesystem': True, 'capabilities': {'drop': ['ALL']}},
                                                    'resources': {'requests': {'cpu': '250m', 'memory': '512Mi'}, 'limits': {'cpu': '1', 'memory': '1Gi'}},
                                                    'readinessProbe': {'exec': {'command': ['sh', '-c', 'mysqladmin ping -h 127.0.0.1 -uroot -p"$MYSQL_ROOT_PASSWORD"']}, 'periodSeconds': 10},
                                                    'livenessProbe': {'tcpSocket': {'port': 3306}, 'periodSeconds': 20},
                                                    'volumeMounts': [{'name': 'datos', 'mountPath': '/var/lib/mysql'},
                                                                     {'name': 'init', 'mountPath': '/docker-entrypoint-initdb.d', 'readOnly': True},
                                                                     {'name': 'run', 'mountPath': '/var/run/mysqld'}, {'name': 'tmp', 'mountPath': '/tmp'}]}],
                                    'volumes': [{'name': 'init', 'configMap': {'name': 'mysql-init', 'defaultMode': 0o555}},
                                                {'name': 'run', 'emptyDir': {}}, {'name': 'tmp', 'emptyDir': {}}]}},
              'volumeClaimTemplates': [{'metadata': {'name': 'datos'}, 'spec': {'accessModes': ['ReadWriteOnce'], 'resources': {'requests': {'storage': '10Gi'}}}}]}},
    {'apiVersion': 'v1', 'kind': 'Service', 'metadata': {'name': 'mysql', 'namespace': NS, 'labels': {'app': 'mysql', 'capa': 'datos'}},
     'spec': {'clusterIP': 'None', 'selector': {'app': 'mysql'}, 'ports': [{'name': 'mysql', 'port': 3306}]}},
]

# ---------- microservicios ----------
for nombre, puerto in PUERTOS.items():
    imagen = f'ghcr.io/c0rvvz/origincrow-{nombre}:1.0.0'
    vols = mont = None
    if nombre == 'catalog-service':
        vols = [{'name': 'archivos', 'persistentVolumeClaim': {'claimName': 'catalogo-archivos'}}]
        mont = [{'name': 'archivos', 'mountPath': '/data/archivos'}]
    mn, mx = ESCALA.get(nombre, (1, 1))
    salud = '/actuator/health' if nombre in ('api-gateway', 'config-service') else None
    lista = [despliegue(nombre, puerto, imagen, 'config' if nombre == 'config-service' else ('borde' if nombre == 'api-gateway' else 'backend'),
                        env_de(nombre), mn, salud, vols, mont)]
    if nombre == 'catalog-service':
        lista.insert(0, {'apiVersion': 'v1', 'kind': 'PersistentVolumeClaim', 'metadata': {'name': 'catalogo-archivos', 'namespace': NS},
                         'spec': {'accessModes': ['ReadWriteOnce'], 'resources': {'requests': {'storage': '5Gi'}}}})
    lista.append(servicio(nombre, puerto, lista[-1]['metadata']['labels']['capa']))
    if mx > mn:
        lista.append(hpa(nombre, mn, mx))
    docs[f'20-{nombre}.yaml'] = lista

# ---------- web (nginx) ----------
web = despliegue('web', 8080, 'ghcr.io/c0rvvz/origincrow-web:1.0.0-k8s', 'web', [{'name': 'NGINX_PUERTO', 'value': '8080'}, {'name': 'NGINX_RESOLVER', 'value': 'kube-dns.kube-system.svc.cluster.local'}, {'name': 'GATEWAY_URL', 'value': 'http://api-gateway.origin-crow.svc.cluster.local:8080'}], 2, '/salud', mem=('64Mi', '256Mi'))
c = web['spec']['template']['spec']['containers'][0]
c['volumeMounts'] = [{'name': 'tmp', 'mountPath': '/tmp'}, {'name': 'conf', 'mountPath': '/etc/nginx/conf.d'}]
web['spec']['template']['spec']['volumes'].append({'name': 'conf', 'emptyDir': {}})
web['spec']['template']['spec']['securityContext'] = {**SEG_POD, 'runAsUser': 101, 'runAsGroup': 101, 'fsGroup': 101}
web['metadata']['annotations'] = {'origincrow/nota': 'Imagen sin root: docker build --build-arg BASE=nginxinc/nginx-unprivileged:1.27-alpine --build-arg PUERTO=8080 -t ghcr.io/c0rvvz/origincrow-web:1.0.0-k8s frontend'}
docs['30-web.yaml'] = [web, servicio('web', 8080, 'web'), hpa('web', 2, 4)]

# ---------- túnel de Cloudflare ----------
tun = despliegue('cloudflared', 2000, 'cloudflare/cloudflared:2025.11.1', 'tunel',
                 [{'name': 'TUNNEL_TOKEN', 'valueFrom': {'secretKeyRef': {'name': 'origin-secretos', 'key': 'TUNNEL_TOKEN'}}},
                  {'name': 'TUNNEL_METRICS', 'value': '0.0.0.0:2000'}], 2, '/ready', mem=('32Mi', '128Mi'))
tc = tun['spec']['template']['spec']['containers'][0]
tc['args'] = ['tunnel', '--no-autoupdate', '--protocol', 'http2', 'run']
tun['spec']['template']['spec']['securityContext'] = {**SEG_POD, 'runAsUser': 65532, 'runAsGroup': 65532, 'fsGroup': 65532}
docs['40-cloudflared.yaml'] = [tun]

# ---------- red Zero Trust dentro del clúster ----------
def np(nombre, selector, desde, puertos):
    return {'apiVersion': 'networking.k8s.io/v1', 'kind': 'NetworkPolicy', 'metadata': {'name': nombre, 'namespace': NS},
            'spec': {'podSelector': selector, 'policyTypes': ['Ingress'],
                     'ingress': [{'from': desde, 'ports': [{'port': p} for p in puertos]}]}}
docs['50-red-zero-trust.yaml'] = [
    {'apiVersion': 'networking.k8s.io/v1', 'kind': 'NetworkPolicy', 'metadata': {'name': 'denegar-todo', 'namespace': NS},
     'spec': {'podSelector': {}, 'policyTypes': ['Ingress']}},
    np('web-solo-desde-tunel', {'matchLabels': {'app': 'web'}}, [{'podSelector': {'matchLabels': {'app': 'cloudflared'}}}], [8080]),
    np('gateway-solo-desde-web', {'matchLabels': {'app': 'api-gateway'}}, [{'podSelector': {'matchLabels': {'app': 'web'}}}], [8080]),
    np('backend-desde-gateway-y-entre-si', {'matchLabels': {'capa': 'backend'}},
       [{'podSelector': {'matchLabels': {'capa': 'borde'}}}, {'podSelector': {'matchLabels': {'capa': 'backend'}}}], list(range(8081, 8089))),
    np('config-solo-microservicios', {'matchLabels': {'capa': 'config'}},
       [{'podSelector': {'matchLabels': {'capa': 'backend'}}}, {'podSelector': {'matchLabels': {'capa': 'borde'}}}], [8888]),
    np('mysql-solo-backend', {'matchLabels': {'capa': 'datos'}}, [{'podSelector': {'matchLabels': {'capa': 'backend'}}}], [3306]),
]

for nombre, lista in docs.items():
    with open(os.path.join(OUT, nombre), 'w') as f:
        f.write('# Generado a partir de docker-compose.yml (Origin Crow). Ver k8s/LEEME.md\n')
        yaml.safe_dump_all(lista, f, sort_keys=False, allow_unicode=True, width=200)
kus = {'apiVersion': 'kustomize.config.k8s.io/v1beta1', 'kind': 'Kustomization', 'namespace': NS, 'resources': sorted(docs)}
with open(os.path.join(OUT, 'kustomization.yaml'), 'w') as f:
    yaml.safe_dump(kus, f, sort_keys=False)
print('ok', len(docs), 'archivos')
