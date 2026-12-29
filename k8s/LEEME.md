# Origin Crow en Kubernetes

Los archivos de esta carpeta se generan desde `docker-compose.yml` con:

```bash
python scripts/generar-k8s.py      # desde la raíz del repositorio
```

Si cambias el compose (una variable nueva, un servicio), vuelve a correrlo en vez de editar los YAML a mano.

| Archivo | Qué crea |
|---|---|
| `00-namespace.yaml` | Espacio `origin-crow` con Pod Security **restricted** |
| `10-mysql.yaml` | MySQL 8.0 (`StatefulSet`, disco de 10 Gi) y el script que crea una base por servicio |
| `20-*.yaml` | Un `Deployment` + `Service` por microservicio y config-service; escalado automático en gateway, ventas, QR y catálogo |
| `30-web.yaml` | nginx con la tienda y el panel (puerto 8080, sin root), 2 a 4 réplicas |
| `40-cloudflared.yaml` | Túnel de Cloudflare (2 réplicas) |
| `50-red-zero-trust.yaml` | Red de confianza cero: todo negado y solo se abren los caminos necesarios |

## Qué se cuida

- Ningún contenedor corre como root, ninguno puede subir privilegios, todos sueltan las *capabilities* de Linux,
  usan `seccomp` y el sistema de archivos es de solo lectura (escriben solo en `/tmp` y volúmenes).
- Ningún pod recibe el token de la API de Kubernetes.
- Red: `cloudflared → web → api-gateway → servicios → MySQL`. Nada más puede hablar con nada
  (por ejemplo, la tienda no puede llegar a MySQL ni al config-service).
- Los secretos salen del `Secret` `origin-secretos`, nunca de los YAML.
- Validado con `kubeconform -strict` (39 recursos válidos) y `kube-linter` (sin errores).

## Paso a paso

Necesitas un clúster (k3s en un servidor, o Docker Desktop con Kubernetes activado), `kubectl` y una cuenta
en un registro de imágenes (aquí `ghcr.io/c0rvvz`; cámbialo en `scripts/generar-k8s.py` si usas otro).

### 1. Construir y subir las imágenes

```powershell
# en la raíz del repositorio
docker compose build
foreach ($s in "api-gateway","auth-service","catalog-service","config-service","garment-service","inventory-service","production-service","qr-service","report-service","sales-service") {
  docker tag "origincrow-$s" "ghcr.io/c0rvvz/origincrow-${s}:1.0.0"
  docker push "ghcr.io/c0rvvz/origincrow-${s}:1.0.0"
}
# La web para Kubernetes usa nginx sin privilegios en el puerto 8080
docker build --build-arg BASE=nginxinc/nginx-unprivileged:1.27-alpine --build-arg PUERTO=8080 -t ghcr.io/c0rvvz/origincrow-web:1.0.0-k8s frontend
docker push ghcr.io/c0rvvz/origincrow-web:1.0.0-k8s
```

(Revisa el nombre exacto de cada imagen con `docker images`; depende del nombre de la carpeta.)
Si el registro es privado, crea el acceso con `kubectl create secret docker-registry` y agrégalo a los pods.

### 2. Crear el espacio y los secretos desde tu `.env`

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl -n origin-crow create secret generic origin-secretos --from-env-file=.env
```

El `.env` no se copia al clúster como archivo: queda como `Secret`. Para cambiar un valor, vuelve a crear el
secreto (`kubectl -n origin-crow delete secret origin-secretos` y el comando de arriba) y reinicia los pods
(`kubectl -n origin-crow rollout restart deploy`).

### 3. Desplegar todo

```bash
kubectl apply -k k8s
kubectl -n origin-crow get pods -w
```

MySQL tarda un par de minutos la primera vez; los servicios se reinician solos hasta que la base esté lista.

### 4. Publicar

El túnel ya queda corriendo. En Cloudflare, las rutas del túnel deben ir a
`http://web.origin-crow.svc.cluster.local:8080` (ver `docs/despliegue/CLOUDFLARE.md`).

### 5. Revisar

```bash
kubectl -n origin-crow get deploy,hpa,netpol
kubectl -n origin-crow logs deploy/api-gateway --tail=50
```

## Notas

- El escalado automático necesita `metrics-server` en el clúster (k3s lo trae).
- Los archivos subidos del catálogo usan un disco de 5 Gi (`ReadWriteOnce`): por eso catalog-service escala
  en el mismo nodo. Para varios nodos, usa un almacenamiento `ReadWriteMany` o un bucket.
- Las imágenes llevan versión fija (`1.0.0`); al publicar cambios sube una versión nueva y cámbiala en el script.
