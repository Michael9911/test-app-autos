# Registro de Autos - Frontend

## Descripción

El proyecto Registro de Autos es una aplicación web frontend construida con **React + Vite** que permite a los usuarios registrar y gestionar su flota de autos. Incluye autenticación JWT, rutas protegidas, diseño responsive con Tailwind CSS y buenas prácticas de clean code.

## Requisitos del Sistema

- **Node.js 18.x o superior**
- **npm 9.x o superior**
- **Git 2.x o superior**

## Instalación y Configuración

1. Instalar las dependencias:
   ```bash
   npm install
   ```

2. Configurar las variables de entorno:
   ```bash
   cp .env.example .env
   ```

3. Ejecutar el proyecto en modo desarrollo:
   ```bash
   npm run dev
   ```

## Dependencias Principales

- **React**
- **React Router DOM**
- **Axios**
- **React Hook Form**
- **Zustand**
- **Vite**
- **Tailwind CSS**
- **ESLint**
- **Prettier**
- **Vitest**
- **@testing-library/react**

## Requisitos Funcionales (RF)

| Número | Descripción |
|--------|-------------|
| RF-01 | Autenticación de usuarios con registro e inicio de sesión |
| RF-02 | Gestión de autos (agregar, editar, eliminar) |
| RF-03 | Protección de rutas para acceder solo a usuarios autenticados |
| RF-04 | Búsqueda y filtrado de autos por diferentes criterios |
| RF-05 | Visualización de estadísticas y resúmenes en la dashboard |

## Requisitos No Funcionales (RNF)

| Número | Descripción |
|--------|-------------|
| RNF-01 | Seguridad en la aplicación (prevención de ataques, manejo seguro de datos) |
| RNF-02 | Diseño responsive para soportar múltiples dispositivos |
| RNF-03 | Rendimiento optimizado para carga rápida de componentes |
| RNF-04 | Accesibilidad para usuarios con discapacidades |
| RNF-05 | Código limpio, bien documentado y fácil de mantener |

## Problemas Comunes

- Si hay errores de dependencias, asegúrate de tener Node.js y npm instalados correctamente.

- Si hay errores de configuración, revisa el archivo `.env` y asegúrate de que las variables de entorno estén correctamente configuradas.

## Licencia

Este proyecto está bajo la licencia MIT. Puedes encontrar más información en el archivo `LICENSE`.