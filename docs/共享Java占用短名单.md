# 共享 Java 占用短名单

权威树是 `portal/park`。校园副本在 `portal/campus`，由门户后端 B 按文件从权威树同步。平台后端 A 与门户后端 B 禁止并行修改同一份 Java。

校园独有、权威树里没有的类（例如 `PortalStudentAuthSummarySource`）不进这张表，也不要由 A 改校园树。AIGC Python、Caddy、new-api 同样不在这张表的范围内。

开工前由占用方加一行；文件同步进另一棵树之后删掉该行。当前占用：无。本文件所在改动只新增 `docs/`，不占用任何 Java。

| 路径 | 占用方(A/B) | 开始时间 | 说明 |
|---|---|---|---|
| — | — | — | 当前无占用 |
