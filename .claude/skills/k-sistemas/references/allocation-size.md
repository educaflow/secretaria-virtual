# allocationSize

`allocationSize` is how many IDs Hibernate pre-allocates from the database sequence per call.

| Allocation Size | Use Case | Trade-offs |
|---|---|---|
| **1** | Low-volume entities, when strict sequential IDs are required | Slowest: DB call per insert |
| **10-20** | Medium-volume entities (users, products) | Balanced performance and waste |
| **50-100** | High-volume entities (logs, events, orders) | Best performance, more wasted IDs on restart |

**Global Default:**

```properties
application.entity.sequence.default_allocation_size = 50
```

**Per-Entity Configuration:**

```properties
application.entity.sequence.MY_ENTITY_SEQ.allocation_size = 100
application.entity.sequence.MY_ENTITY_2_SEQ.allocation_size = 20
application.entity.sequence.MY_ENTITY_3_SEQ.allocation_size = 1
```

**Configuration Priority** (highest to lowest):

1. `allocationSize` defined in entity XML definition
2. Per-entity configuration: `application.entity.sequence.<SEQUENCE_NAME>.allocation_size`
3. Global default: `application.entity.sequence.default_allocation_size`
4. Fallback default: `1`

> **⚠️ Warning:** the allocation size **MUST** match the database sequence's `INCREMENT BY`, else ID collisions or gaps:
>
> ```sql
> -- in case of a new entity
> CREATE SEQUENCE MY_ENTITY_SEQ START WITH 1 INCREMENT BY 50;
> -- in case of existing entity
> ALTER SEQUENCE MY_ENTITY_SEQ INCREMENT BY 50;
> ```
