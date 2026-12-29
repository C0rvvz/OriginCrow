# Origin Crow en Cloudflare, paso a paso

Resultado final:

| Dirección | Qué es | Quién entra |
|---|---|---|
| `https://tudominio.com` (y `www`) | Tienda | Cualquiera |
| `https://admin.tudominio.com` | Panel del administrador | Solo el correo del equipo que Cloudflare Access deje pasar |

```
visitante ─https─> Cloudflare (WAF, bots, Turnstile) ─túnel─> cloudflared ─> web (nginx) ─/api─> api-gateway ─> servicios
equipo ───https─> Cloudflare Access (correo + código) ─túnel─> mismo nginx (admin.) ─> gateway verifica el token de Access
```

El servidor no abre puertos: todo entra por el túnel. Los menús pueden moverse un poco en el panel
de Cloudflare; si no encuentras uno, búscalo en el buscador de arriba del panel.

## 1. Dominio

1. Compra el dominio (por ejemplo en Cloudflare Registrar o en uno colombiano para `.co`).
2. En el panel de Cloudflare: **Add a domain**, plan **Free**.
3. Donde lo compraste, cambia los *nameservers* por los dos que te da Cloudflare. Espera a que diga **Active**.
4. **DNS > Settings > DNSSEC > Enable** y copia el registro DS en tu registrador (si lo compraste en Cloudflare es automático).

## 2. Túnel con el dominio

1. **Networking > Tunnels > Create Tunnel**, tipo **Cloudflared**, nombre `origin-crow`.
2. Copia el token (el texto largo después de `--token`). Va **solo** en el `.env`: `TUNNEL_TOKEN=...`. Es secreto.
3. En el túnel, **Routes > Add route > Published application**, crea tres rutas, todas al servicio `http://web:80`
   (en Kubernetes: `http://web.origin-crow.svc.cluster.local:8080`):

   | Subdominio | Dominio | Servicio |
   |---|---|---|
   | (vacío) | tudominio.com | `http://web:80` |
   | `www` | tudominio.com | `http://web:80` |
   | `admin` | tudominio.com | `http://web:80` |

   nginx decide por el nombre: en `admin.` solo sirve el panel (y manda la tienda al dominio raíz);
   en el dominio raíz manda `/admin` a `admin.` y Google no indexa el panel.

## 3. Zero Trust para el panel (Cloudflare Access)

1. Entra a **Zero Trust** (el plan gratis cubre hasta 50 personas). La primera vez te pide un **nombre de equipo**:
   tu dominio de equipo queda como `nombre.cloudflareaccess.com`.
2. **Integrations > Identity providers**: deja **One-time PIN** (código al correo) y, si quieren, agrega **Google**.
3. **Access controls > Applications > Create new application > Self-hosted and private**.
   - **Add public hostname**: subdominio `admin`, dominio `tudominio.com`.
   - **Access policies**: crea una política **Allow** con la regla **Emails** = los correos del equipo
     (los mismos con los que entran al panel). Todo lo demás queda negado.
   - **Session duration**: `8h` o menos.
   - Guarda con **Create**.
4. Abre la aplicación (**Edit > Additional settings**) y copia el **Application Audience (AUD) Tag**.
5. En el `.env`:

   ```
   CF_ACCESS_TEAM_DOMAIN=nombre.cloudflareaccess.com
   CF_ACCESS_AUD=el-aud-que-copiaste
   CF_ACCESS_MISMO_CORREO=true
   ```

6. Reinicia el gateway: `docker compose up -d api-gateway`.

Desde ese momento las cuentas del equipo **solo** funcionan pasando por Access: el gateway revisa la firma del
token `Cf-Access-Jwt-Assertion` con las llaves de `https://nombre.cloudflareaccess.com/cdn-cgi/access/certs`,
el emisor, la audiencia y la vigencia. Desde la tienda o con una contraseña robada responde
*"Las cuentas del equipo solo funcionan desde el panel protegido del administrador"*.

**Probarlo:** abre `https://admin.tudominio.com` en una ventana privada → Cloudflare pide el correo y un código
→ luego aparece el login del panel. En `https://tudominio.com/cuenta`, intenta entrar con la cuenta del administrador:
debe negarlo.

## 4. "No soy un robot" (Turnstile)

1. **Turnstile > Add widget**. Nombre `Origin Crow`, dominios `tudominio.com` y `admin.tudominio.com`,
   modo **Managed**.
2. En el `.env`: `TURNSTILE_SITE_KEY=` (la pública) y `TURNSTILE_SECRET_KEY=` (la secreta, nunca en el frontend).
3. `docker compose up -d auth-service sales-service`.

## 5. Cifrado

**SSL/TLS**:
- **Overview**: modo **Full (strict)**.
- **Edge Certificates**: **Always Use HTTPS** = On, **Minimum TLS Version** = 1.2, **TLS 1.3** = On,
  **HSTS** = On con `max-age` de 6 meses (nginx ya manda la cabecera; aquí se refuerza),
  **Automatic HTTPS Rewrites** = On.

## 6. Reglas de seguridad (WAF y bots)

En **Security** del dominio:

1. **Bots > Bot Fight Mode** = On.
2. **Security rules > Managed rules**: activa el conjunto administrado gratis de Cloudflare.
3. **Security rules > Custom rules > Create rule**:
   - *Bloquear escáneres*: si `URI Path` contiene `/.env`, `/.git`, `/wp-admin`, `/wp-login.php` o `/phpmyadmin` → **Block**.
   - *Panel solo por Access*: si `Hostname` es `admin.tudominio.com` y `URI Path` empieza por `/api/` y no
     existe la cabecera `Cf-Access-Jwt-Assertion` → **Block** (es una segunda barrera; el gateway ya lo valida).
4. **Security rules > Rate limiting rules** (el plan gratis trae una):
   - Si `URI Path` empieza por `/api/auth/` → más de 20 peticiones en 10 segundos por IP → **Block** 10 segundos.
   nginx y auth-service ya limitan por su cuenta; esto frena el ataque antes de llegar a tu PC.

## 7. Correo (Brevo) para que no llegue a spam ni puedan suplantarte

1. En Brevo: **Senders, Domains & Dedicated IPs > Domains > Add a domain** y copia los registros que te da.
2. En Cloudflare **DNS > Records** agrega los TXT/CNAME de **SPF**, **DKIM** y **DMARC** que te dio Brevo
   (DMARC: empieza con `v=DMARC1; p=quarantine; rua=mailto:tu-correo`).
3. En el `.env`: `BREVO_API_KEY=` y `MAIL_FROM=hola@tudominio.com` (un remitente de tu dominio).

## 8. Variables finales del `.env` para publicar

```
PUBLIC_BASE_URL=https://tudominio.com
CORS_ALLOWED_ORIGINS=https://tudominio.com,https://www.tudominio.com,https://admin.tudominio.com
ORDER_SANDBOX_PAYMENTS=false
TUNNEL_TOKEN=...            (secreto)
CF_ACCESS_TEAM_DOMAIN=...   CF_ACCESS_AUD=...
TURNSTILE_SITE_KEY=...      TURNSTILE_SECRET_KEY=...   (secreta)
BREVO_API_KEY=...           (secreta)
CONFIG_PASSWORD=...         (secreta)
```

Arranque: `docker compose --profile tunel up -d --build`.

## 9. Lista de comprobación

- [ ] `https://tudominio.com` abre la tienda con candado y sin avisos.
- [ ] `https://tudominio.com/admin` lleva a `https://admin.tudominio.com/admin`.
- [ ] `https://admin.tudominio.com` pide el código de Cloudflare antes del login del panel.
- [ ] La cuenta del administrador no entra desde `/cuenta` de la tienda.
- [ ] `https://admin.tudominio.com/robots.txt` dice `Disallow: /`.
- [ ] `https://tudominio.com/sitemap.xml` muestra las direcciones con tu dominio.
- [ ] Crear cuenta pide "no soy un robot" y llega el correo de confirmación.
- [ ] Pagar no se aprueba solo (`ORDER_SANDBOX_PAYMENTS=false`).
- [ ] `https://tudominio.com/.env` responde bloqueado o 404.
- [ ] Prueba de cabeceras: https://securityheaders.com y https://www.ssllabs.com/ssltest/ con tu dominio.

## 10. Con Kubernetes en vez de Docker Compose

Ver `k8s/LEEME.md`. El túnel corre como `Deployment` (`40-cloudflared.yaml`, 2 réplicas) con el mismo
`TUNNEL_TOKEN`, y las rutas del paso 2 apuntan a `http://web.origin-crow.svc.cluster.local:8080`.
