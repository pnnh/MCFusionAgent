# Research: 004 docs-alpha

## Decision: 文档落点

- **R1**: 用户可读文档放 `docs/`（非仅 `specs/`），因 alpha 读者通常不跟 Speckit。
- **R2**: 错误码表以 `ErrorCodes.java` 为唯一权威清单；capabilities 的 `tools.*.error` 复用同码。
- **R3**: 不单独复制整份 toml 示例到多处；HTTP 指南描述键名，首次运行生成带注释的官方 toml。
