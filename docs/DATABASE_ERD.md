# Trend Mart database ER diagram

```mermaid
erDiagram
    CUSTOMERS ||--o{ ORDERS : places
    CATEGORIES ||--o{ PRODUCTS : contains
    ORDERS ||--|{ ORDER_ITEMS : contains
    PRODUCTS ||--o{ ORDER_ITEMS : appears_in

    CUSTOMERS {
        int customer_id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar address
        varchar role
        timestamp created_at
    }
    CATEGORIES {
        int category_id PK
        varchar category_name UK
    }
    PRODUCTS {
        int product_id PK
        int category_id FK
        varchar product_name
        text description
        decimal price
        int stock_quantity
        varchar image_url
        timestamp created_at
    }
    ORDERS {
        int order_id PK
        int customer_id FK
        timestamp order_date
        decimal total_amount
        varchar status
    }
    ORDER_ITEMS {
        int order_item_id PK
        int order_id FK
        int product_id FK
        int quantity
        decimal unit_price
    }
```

## Relationship explanation
- One customer can place many orders; each order belongs to one customer.
- One category can contain many products; a product can have zero or one category.
- One order contains one or more order items.
- One product can appear in many order items.
- `ORDER_ITEMS` resolves the many-to-many relationship between orders and products and stores the purchase-time unit price.
