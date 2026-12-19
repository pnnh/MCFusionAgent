# Research: JEI 可选增强

## Decision: 显式 `fusion.jei.*` 增强，而不是改写默认结果

- **Rationale**: 避免 25610 在装/不装 JEI 时主字段漂移。
- **Alternatives considered**: 默认结果附加 jei 对象。更方便，但容易被调用方误当作主契约。

## Decision: 专用服务端即使安装 JEI 也拒绝增强

- **Rationale**: JEI 浏览 Runtime 是客户端能力。
- **Alternatives considered**: 服务端尝试加载 JEI API。不稳定且无必要。
