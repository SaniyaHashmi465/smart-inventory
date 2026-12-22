```mermaid
erDiagram
  USERS ||--o{ REFRESH_TOKEN : has
  USERS ||--o{ STOCK_MOVEMENT : records
  CATEGORY ||--o{ PRODUCT : groups
  SUPPLIER |o--o{ PRODUCT : supplies
  PRODUCT ||--o{ BATCH : "stocked as"
  BATCH ||--o{ STOCK_MOVEMENT : logs
  SUPPLIER ||--o{ PURCHASE_ORDER : receives
  PURCHASE_ORDER ||--|{ PURCHASE_ITEM : contains
  SALES_ORDER ||--|{ SALES_ITEM : contains
```