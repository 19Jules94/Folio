# Arquitectura

Una actividad, Compose, ViewModel, dominio Kotlin puro y repositorio Room. View para captura de MotionEvent.

## Flujo y responsabilidades

```mermaid
flowchart LR
  UI[LibraryScreen, Editor, Settings] -->|eventos| Desk
  Desk --> Store
  Store -->|StateFlow| UI
  Store -->|cola IO| Archive --> Room
  UI --> InkView
  InkView -->|pausa| Recognizer
  InkView -->|operación terminada| History --> Desk
```

```mermaid
erDiagram
  Library ||--o{ Folder : contiene
  Library ||--o{ Book : contiene
  Library ||--|| Prefs : configura
  Folder o|--o{ Book : organiza
  Book ||--|{ Page : ordena
  Page ||--o{ Element : ordena
  Element ||--o| Line : tinta
  Element ||--o| Figure : figura
  Line ||--|{ Sample : agrupa
```

El segundo diagrama es lógico. La tabla física Block se identifica por clave y número de parte. Un solo módulo mantiene el coste de compilación bajo. Domain.kt usa Kotlin y serialización sin Android. La actividad inyecta Store en Desk y Archive recibe el DAO. El ViewModel procesa operaciones, la UI retiene navegación y diálogos restaurables. InkView mantiene la entrada en curso, la propuesta temporal y las cachés de dibujo. La selección de UUID reside en Compose. El reconocimiento se calcula en Default y la persistencia se ejecuta en IO. El contador de revisión distingue las escrituras pendientes y permite liberar páginas ya guardadas. Véase [ADR 005](adr/005-continuous.md). Ver [ADR 003](adr/003-smart-ink.md) y [modelo](DOCUMENT_MODEL.md). El motor entrega una operación al levantar el puntero. Las páginas se identifican por UUID y usan cuatro unidades por milímetro aproximadamente.

Ver [entrada](adr/001-ink.md) y [almacenamiento](adr/002-storage.md). Extender por tipos de contenido y adaptadores de entrada sin cambiar coordenadas antiguas. Antes de evolucionar el esquema, añadir fixtures y pruebas de migración.

Folio Backup usa un snapshot lógico de Store y conserva la escritura por bloques de Archive. El controlador de copia usa SAF para seleccionar el archivo y caché privada para la preparación. El códec de intercambio usa los mismos modelos y el lector de páginas v1/v2. La importación añade páginas e índice en una sola transacción y publica el nuevo estado solo tras el commit. [ADR 006](adr/006-backup.md)
