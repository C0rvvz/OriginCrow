# Origin Crow frente a MITRE ATT&CK

Este documento revisa cómo un atacante podría ir contra la tienda, el panel del administrador y la
infraestructura de Origin Crow, usando el catálogo **MITRE ATT&CK® Enterprise**
(https://attack.mitre.org/). Para cada técnica se indica qué control ya está en el código y qué falta.

**Alcance:** tienda pública (React + nginx), panel del administrador (`admin.dominio`), API Gateway,
9 microservicios Spring Boot + config-service, MySQL, túnel de Cloudflare, Docker/Kubernetes.

**Leyenda:** ✅ cubierto · 🟡 cubierto en parte · 🔴 pendiente

## 1. Resumen

| # | Técnica (ID) | Táctica | Estado |
|---|---|---|---|
| 1 | Exploit Public-Facing Application (T1190) | Acceso inicial | ✅ |
| 2 | Brute Force: Password Guessing / Spraying / Credential Stuffing (T1110.001/.003/.004) | Acceso a credenciales | ✅ |
| 3 | Valid Accounts (T1078) | Acceso inicial / persistencia | ✅ |
| 4 | Account Discovery (T1087) | Descubrimiento | ✅ |
| 5 | Steal Web Session Cookie (T1539) | Acceso a credenciales | 🟡 |
| 6 | Use Alternate Authentication Material: Application Access Token (T1550.001) | Movimiento lateral | ✅ |
| 7 | Drive-by Compromise (T1189) / JavaScript (T1059.007) | Acceso inicial / ejecución | ✅ |
| 8 | Active Scanning (T1595.002 / .003) | Reconocimiento | ✅ |
| 9 | Network / Endpoint Denial of Service (T1498 / T1499.003) | Impacto | 🟡 |
| 10 | Unsecured Credentials: Credentials In Files (T1552.001) | Acceso a credenciales | ✅ |
| 11 | Create Account (T1136) | Persistencia | ✅ |
| 12 | Account Manipulation (T1098) | Persistencia | 🟡 |
| 13 | Modify Authentication Process (T1556) | Persistencia | ✅ |
| 14 | Multi-Factor Authentication Request Generation (T1621) | Acceso a credenciales | 🟡 |
| 15 | Adversary-in-the-Middle (T1557) | Acceso a credenciales | ✅ |
| 16 | Phishing: Spearphishing Link (T1566.002) | Acceso inicial | 🟡 |
| 17 | Server Software Component: Web Shell (T1505.003) | Persistencia | ✅ |
| 18 | Escape to Host (T1611) | Escalamiento | ✅ |
| 19 | Supply Chain Compromise: Software Supply Chain (T1195.002) | Acceso inicial | 🟡 |
| 20 | Impair Defenses (T1562.001) / Indicator Removal (T1070) | Evasión | 🟡 |
| 21 | Data from Information Repositories (T1213) / Cloud Storage (T1530) | Recolección | ✅ |
| 22 | Data Destruction (T1485) | Impacto | 🔴 |

## 2. Detalle por técnica

### 1. Exploit Public-Facing Application — T1190
https://attack.mitre.org/techniques/T1190/

**Cómo atacarían:** inyección SQL en el catálogo o los pedidos, rutas internas expuestas
(`/actuator`), errores con trazas de Java.

**Controles en el código**
- Solo el servicio `web` (nginx) sale a internet por el túnel. Gateway, microservicios y MySQL no publican puertos (en Docker escuchan en `127.0.0.1`; en Kubernetes son `ClusterIP` con `NetworkPolicy` de negación por defecto, `k8s/50-red-zero-trust.yaml`).
- Acceso a datos con Spring Data JPA (consultas con parámetros, sin SQL concatenado).
- Validación de entrada con Bean Validation (`@Valid`, `@Size`, `@Email`) en los DTO.
- `/actuator` y archivos ocultos devuelven 404 en nginx; `server.error.include-stacktrace=never` en la configuración común del config-service.
- El API Gateway aplica una lista blanca de rutas (`AccessPolicy`): lo que no está declarado se rechaza.

**Prueba:** `pruebas/seguridad_e2e.py` (rutas internas, cabeceras, errores sin trazas).

### 2. Brute Force — T1110.001 / T1110.003 / T1110.004
https://attack.mitre.org/techniques/T1110/

**Controles**
- nginx limita el acceso (`zone=acceso`, 10 por minuto por visitante, con ráfaga corta) en login, registro, recuperar contraseña y reenviar correo.
- "No soy un robot" (Cloudflare Turnstile) en login, registro, recuperar, reenviar, cambiar correo, pedido, pago y login del panel. Se verifica en el servidor (`CaptchaService`), y si Cloudflare no responde se rechaza (falla cerrado).
- 5 contraseñas equivocadas en 15 minutos bloquean esa cuenta 15 minutos (`SeguridadService`), sin importar desde cuántas IP lleguen (frena el *password spraying* distribuido).
- Contraseñas con BCrypt (`PasswordService`) y reglas de longitud y complejidad.
- En Cloudflare (ver `docs/despliegue/CLOUDFLARE.md`): regla de rate limiting en `/api/auth/*` y Bot Fight Mode.

### 3. Valid Accounts — T1078
https://attack.mitre.org/techniques/T1078/

Si alguien roba la contraseña de un administrador:
- **Zero Trust:** las cuentas del equipo (`ADMIN`, `OPERADOR`, …) solo funcionan si la petición trae un token válido de Cloudflare Access (`Cf-Access-Jwt-Assertion`). El gateway comprueba la firma RS256 con las llaves públicas del equipo, el emisor, la audiencia (AUD) y la vigencia (`CloudflareAccessVerifier`). Con `CF_ACCESS_MISMO_CORREO=true`, el correo de Access debe ser el mismo de la cuenta del panel.
- Así, una contraseña robada no sirve desde la tienda ni desde otro dominio: hace falta además pasar la política de Access (correo + código de un solo uso o Google).
- Roles con mínimo privilegio en el gateway y en cada servicio (RNF05).

**Prueba:** `CloudflareAccessVerifierTest` (5 casos: firma válida, audiencia ajena, vencido, algoritmo distinto, integración con el filtro).

### 4. Account Discovery — T1087
https://attack.mitre.org/techniques/T1087/

- "Recuperar contraseña" y "Reenviar correo" responden siempre el mismo mensaje, exista o no la cuenta.
- El aviso "Confirma tu correo" solo aparece **después** de validar la contraseña, así no sirve para saber qué correos están registrados.
- La ficha pública de una prenda (QR) no muestra datos del comprador (RNF06).

### 5. Steal Web Session Cookie — T1539 🟡
https://attack.mitre.org/techniques/T1539/

- El token de sesión (JWT) se guarda en `localStorage`. Un XSS podría leerlo; lo frena la CSP estricta (`script-src 'self'` + dominios de Google, Facebook y Turnstile, `object-src 'none'`, `frame-ancestors 'none'`) y que React escapa el contenido.
- El JSON-LD escapa `<` para que un nombre de producto no pueda cerrar la etiqueta `<script>` (probado en Vitest).
- **Pendiente:** mover la sesión a una cookie `HttpOnly; Secure; SameSite=Strict` emitida por el gateway, y acortar la vida del token del equipo (hoy 24 h, `APP_JWT_EXPIRATION_MS`; recomendado 1–2 h para el panel).

### 6. Application Access Token — T1550.001
https://attack.mitre.org/techniques/T1550/001/

- Tokens firmados con HS256 y secreto largo (`APP_JWT_SECRET`, solo en `.env`), con expiración.
- Cerrar sesión revoca el token (`RevokedToken`); cada cuenta guarda `sesiones_desde`, y todo token emitido antes de esa fecha deja de servir. Las cuentas del equipo tienen una sola sesión activa, el administrador puede cerrar las sesiones de cualquiera y el cliente puede cerrar las suyas desde su perfil.
- Para el equipo, el token por sí solo no basta: también se exige el token de Access (punto 3).

### 7. Drive-by Compromise / JavaScript — T1189 / T1059.007
https://attack.mitre.org/techniques/T1189/ · https://attack.mitre.org/techniques/T1059/007/

- CSP sin `unsafe-eval` en producción; solo scripts propios y de los proveedores de inicio de sesión y Turnstile.
- `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, `Permissions-Policy`.
- Los archivos subidos (diseños, fotos) se guardan fuera de la carpeta pública y se sirven con su tipo; el estudio no ejecuta código del usuario.

### 8. Active Scanning — T1595.002 / T1595.003
https://attack.mitre.org/techniques/T1595/

- Solo el túnel es visible; la IP del PC/servidor no se publica (no hay puertos abiertos).
- El sitio del administrador va con `noindex` y `robots.txt` que bloquea todo; el `sitemap.xml` no existe en ese dominio.
- En Cloudflare: WAF administrado + reglas para `wp-admin`, `.env`, `.git` (ver guía).

### 9. Denial of Service — T1498 / T1499.003 🟡
https://attack.mitre.org/techniques/T1498/ · https://attack.mitre.org/techniques/T1499/003/

- Cloudflare absorbe el DDoS de red (T1498) por delante del túnel.
- nginx limita peticiones por visitante (`acceso`, `pedidos`, `api`); máximo de pedidos sin pagar por cliente; tiempos de espera cortos hacia Turnstile y Brevo.
- En Kubernetes: `requests/limits` y escalado automático (HPA) de gateway, ventas, QR y catálogo.
- **Pendiente:** con Docker Compose en un solo PC no hay réplicas; si el PC cae, la tienda cae.

### 10. Credentials In Files — T1552.001
https://attack.mitre.org/techniques/T1552/001/

- `.env` y `cypress.env.json` están en `.gitignore`, no entran al zip y Jenkins falla si aparecen en el repositorio (primera etapa del `Jenkinsfile`).
- Los secretos de Facebook y de Turnstile solo existen en el `.env` (el frontend recibe la llave pública).
- Kubernetes lee los secretos de `origin-secretos` (creado desde el `.env`, nunca en YAML); Ansible guarda el `.env` cifrado con `ansible-vault` y lo deja con permisos `0600`.
- config-service pide usuario y contraseña (`CONFIG_PASSWORD`) y no tiene secretos en sus archivos.

### 11. Create Account — T1136
https://attack.mitre.org/techniques/T1136/

- El registro público solo crea clientes (`CLIENTE`); las cuentas del equipo solo las crea un administrador desde el panel.
- Correo confirmado antes del primer inicio de sesión + "no soy un robot": frena cuentas falsas en masa.

### 12. Account Manipulation — T1098 🟡
https://attack.mitre.org/techniques/T1098/

- Cambiar el correo exige la contraseña y vuelve a pedir confirmación del correo nuevo.
- **Pendiente:** avisar por correo al dueño cuando cambian su correo o contraseña, y registrar en un log de auditoría quién cambió roles en el panel.

### 13. Modify Authentication Process — T1556
https://attack.mitre.org/techniques/T1556/

- Los contenedores corren sin root y en Kubernetes con sistema de archivos de solo lectura, así que no se puede cambiar el código de autenticación en caliente.
- Imágenes construidas en Jenkins desde el repositorio; config-service sirve la configuración (cambiarla exige su contraseña).

### 14. MFA Request Generation — T1621 🟡
https://attack.mitre.org/techniques/T1621/

- El segundo factor del panel lo pone Cloudflare Access (código de un solo uso por correo o Google). Los códigos expiran y Access limita los intentos.
- **Pendiente:** si usan Google como proveedor, activar la verificación en dos pasos en esas cuentas de Google.

### 15. Adversary-in-the-Middle — T1557
https://attack.mitre.org/techniques/T1557/

- HTTPS de punta a punta hasta Cloudflare; HSTS (`Strict-Transport-Security`); el túnel cifra el tramo Cloudflare → servidor.
- En la guía: SSL/TLS en "Full (strict)", "Always Use HTTPS", TLS mínimo 1.2 y DNSSEC.

### 16. Spearphishing Link — T1566.002 🟡
https://attack.mitre.org/techniques/T1566/002/

- Correos de Brevo con dominio propio: la guía pide SPF, DKIM y DMARC para que nadie suplante a Origin Crow.
- Los enlaces de confirmar y recuperar son de un solo uso, vencen (confirmar: 24 h; recuperar: 30 min) y se guardan como hash SHA-256.
- **Pendiente:** publicar en la página de ayuda que Origin Crow nunca pide la contraseña por WhatsApp ni por correo.

### 17. Web Shell — T1505.003
https://attack.mitre.org/techniques/T1505/003/

- nginx sirve archivos estáticos y no ejecuta código; los archivos subidos no quedan en una ruta que el servidor interprete.
- Contenedores sin root (`USER 10001`, nginx sin privilegios en Kubernetes) y `readOnlyRootFilesystem`.

### 18. Escape to Host — T1611
https://attack.mitre.org/techniques/T1611/

- Kubernetes: espacio de nombres con Pod Security `restricted`, `allowPrivilegeEscalation: false`, `capabilities: drop ALL`, `seccompProfile: RuntimeDefault`, sin token de cuenta de servicio montado.
- Validado con `kube-linter` (0 errores) y `kubeconform` (39 recursos válidos).

### 19. Software Supply Chain — T1195.002 🟡
https://attack.mitre.org/techniques/T1195/002/

- `npm audit` en Jenkins (falla con vulnerabilidades altas); `package-lock.json` fijado; imágenes base con versión (`nginx:1.27-alpine`, `cloudflared:2025.11.1`, `mysql:8.0`).
- **Pendiente:** OWASP Dependency-Check o `mvn versions:display-dependency-updates` para el backend, y Dependabot en GitHub.

### 20. Impair Defenses / Indicator Removal — T1562.001 / T1070 🔴
https://attack.mitre.org/techniques/T1562/001/ · https://attack.mitre.org/techniques/T1070/

- auth-service guarda los eventos de seguridad (inicios de sesión, fallos, bloqueos, cambios de cuenta) en su base de datos durante 90 días, y el panel los muestra en "Seguridad". Cloudflare Access guarda su propio registro de quién entró al panel, fuera del servidor.
- **Pendiente:** si alguien toma el servidor puede borrar la base; la documentación del proyecto prevé enviar los registros a ELK y las métricas a Prometheus/Grafana con alertas; mientras tanto, activar *Logpush* o revisar *Security Events* en Cloudflare.

### 21. Data from Repositories / Cloud Storage — T1213 / T1530
https://attack.mitre.org/techniques/T1213/ · https://attack.mitre.org/techniques/T1530/

- Una base de datos por servicio, cada una con su usuario (`database/init.sh`); un servicio comprometido no lee las tablas de otro.
- En Kubernetes solo los microservicios hablan con MySQL (NetworkPolicy).
- El cliente puede descargar sus datos y eliminar su cuenta (Ley 1581 de 2012).

### 22. Data Destruction — T1485 🔴
https://attack.mitre.org/techniques/T1485/

- **Pendiente:** copias diarias de MySQL fuera del servidor (por ejemplo `mysqldump` cifrado a un bucket R2 de Cloudflare) y probar una restauración al mes.

## 3. Lo siguiente que conviene hacer (en orden)

1. Sesión en cookie `HttpOnly` y token del panel de 1–2 h (T1539).
2. Copias de seguridad automáticas de MySQL (T1485).
3. Avisos por correo al cambiar correo o contraseña y log de auditoría del panel (T1098).
4. Registros centralizados (ELK) y alertas (Prometheus/Grafana), como prevé la documentación (T1562, T1070).
5. Revisión de dependencias del backend en Jenkins (T1195.002).
