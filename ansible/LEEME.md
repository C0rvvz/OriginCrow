# Desplegar Origin Crow con Ansible

Prepara un servidor Ubuntu desde cero y deja la tienda en línea por el túnel de Cloudflare:
instala Docker, crea un usuario sin privilegios, cierra todos los puertos de entrada salvo SSH,
activa los parches automáticos, descarga el código, escribe el `.env` (cifrado) y arranca todo.

## Una sola vez

```bash
pip install ansible
ansible-galaxy collection install -r requirements.yml
cp inventario.ini.ejemplo inventario.ini          # pon la IP de tu servidor
ansible-vault create group_vars/secretos.yml      # pide una contraseña para cifrar
```

En `secretos.yml` pega tu `.env` así (con dos espacios delante de cada línea):

```yaml
origin_env: |
  MYSQL_ROOT_PASSWORD=...
  APP_JWT_SECRET=...
  CONFIG_PASSWORD=...
  TUNNEL_TOKEN=...
  ORDER_SANDBOX_PAYMENTS=false
```

`inventario.ini` y `group_vars/secretos.yml` no se suben al repositorio.

## Desplegar o actualizar

```bash
ansible-playbook -i inventario.ini desplegar.yml --ask-vault-pass -e @group_vars/secretos.yml
```

Si el código o el `.env` cambiaron, reconstruye y reinicia los contenedores; si no, no toca nada.

Validado con `ansible-playbook --syntax-check` y `ansible-lint` (perfil *production*, 0 fallas).
En Windows, Ansible se corre desde WSL.
