# allocationSize

How many IDs Hibernate pre-allocates per sequence call: `1` for low volume or strictly sequential IDs, `10-20` medium, `50-100` high volume (more wasted IDs on restart).

**Configuration Priority** (highest to lowest):

1. `allocationSize` defined in entity XML definition
2. Per-entity configuration: `application.entity.sequence.<SEQUENCE_NAME>.allocation_size` (e.g. `application.entity.sequence.MY_ENTITY_SEQ.allocation_size = 100`)
3. Global default: `application.entity.sequence.default_allocation_size` (e.g. `= 50`)
4. Fallback default: `1`

> **⚠️ Warning:** the allocation size **MUST** match the database sequence's `INCREMENT BY`, else ID collisions or gaps:
>
> ```sql
> CREATE SEQUENCE MY_ENTITY_SEQ START WITH 1 INCREMENT BY 50; -- new entity
> ALTER SEQUENCE MY_ENTITY_SEQ INCREMENT BY 50;               -- existing entity
> ```
