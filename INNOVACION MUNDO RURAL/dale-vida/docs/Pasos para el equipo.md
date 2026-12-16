---
tags: [dalevida, supabase, checklist]
actualizado: 2026-12-12
---
# Pasos manuales para el equipo

Cosas que **no** puede hacer el código: hay que hacerlas a mano en Supabase, en GitHub o en el ordenador de cada uno. Marcad cada casilla al terminar (en Obsidian se puede hacer clic).
Detalle de cada paso: [[GUIA_INICIO]] §2 y §3.6. Volver a [[00 Inicio]].

## Una vez por persona
- [ ] Instalar JDK 25 (Temurin) y Docker Desktop.
- [ ] Clonar el repositorio y abrir la carpeta `INNOVACION MUNDO RURAL` como *vault* de Obsidian. Para sincronizar con el plugin Obsidian Git, en sus ajustes poner *Custom base path* en `..` (el repositorio está una carpeta por encima de la bóveda), o simplemente hacer `git pull` antes de abrir.
- [ ] Arrancar la API en local siguiendo [[dale-vida/README|el README]]. Debe pasar `./mvnw verify` en verde.
- [ ] Acceso al gestor de contraseñas del equipo (Bitwarden o similar). **Nunca** contraseñas por WhatsApp.
- [ ] (Recomendado) Instalar `gitleaks` como *pre-commit hook* para que Git bloquee commits con secretos.

## Supabase · proyecto `dalevida-dev` (lo hace una persona)
- [ ] Crear el proyecto en una **región de la UE** (Frankfurt, por ejemplo). Contraseña de base de datos generada por Supabase y guardada **directamente** en el gestor de contraseñas.
- [ ] **Settings → Data API**: comprobar que `dalevida` **no** está en *Exposed schemas*. Si se puede desactivar la Data API, desactivarla.
- [ ] **Authentication**:
  - [ ] *Allow new users to sign up*: desactivado.
  - [ ] Solo el proveedor Email, con confirmación de correo.
  - [ ] Contraseñas de 12 caracteres como mínimo.
  - [ ] MFA TOTP activado.
  - [ ] JWT con claves **asimétricas** (ES256 o RS256).
- [ ] **Database → Settings**: activar *Enforce SSL* y descargar el certificado CA. Se guarda **fuera** del repositorio.
- [ ] Copiar la cadena del **Session pooler** (botón *Connect*) y pasarla a formato JDBC (ver `backend/.env.example`).
- [ ] Arrancar la API **una vez** contra Supabase con el usuario `postgres` como `DB_USER` y `DB_MIGRATION_USER`. Flyway crea las tablas.
- [ ] En el *SQL Editor*, dar contraseña a `dalevida_app` (ver [[GUIA_INICIO#3.6 Pasos manuales en cada entorno (una sola vez)]]). Luego borrar esa línea del historial del editor.
- [ ] Cambiar `DB_USER` a `dalevida_app.<ref>` en el `.env` de cada uno.
- [ ] Invitar al primer gestor y darle rol ADMIN (mismo apartado de la guía).
- [ ] **Advisors → Security Advisor**: sin avisos.
- [ ] Prueba S-3c de [[SEGURIDAD]]: con la clave publicable no se obtiene ningún dato.

## GitHub
- [ ] Comprobar que el workflow *Dale Vida backend* sale en verde. Ver [[Integracion continua]].
- [ ] Proteger la rama principal: obligar a que la CI esté en verde antes de mezclar.
- [ ] **Urgente:** el repo tiene un archivo `Backup-codes-…txt` en la raíz con códigos de recuperación. Hay que **generar códigos nuevos** (los subidos ya no son seguros), guardarlos en el gestor de contraseñas y borrar el archivo del repositorio.
