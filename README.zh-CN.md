<div align="center">
  <img src="./docs/assets/logo.gif" width="225" height="225" alt="GregTech Nexus Addon logo">
  <h1>GregTech Nexus Addon</h1>
  <p><a href="README.md">English</a> · <a href="README.pt-BR.md">Português</a> · <strong>中文</strong></p>
  <p><strong>The Nexus of Steam & Steel</strong></p>
  <p>
    <a href="https://github.com/raishxn/GregTech-Nexus-Addon/releases">发布</a> ·
    <a href="https://type-omega.github.io/GregTech-Nexus-Addon/">Wiki</a> ·
    <a href="https://type-omega.github.io/GregTech-Nexus-Addon/roadmap/">路线图</a> ·
    <a href="./THIRD_PARTY_NOTICES.md">致谢与授权</a> ·
    <a href="https://discord.gg/TW5vugknk5">Discord</a>
  </p>
</div>

## 🚀 托管你的 GTNA 工厂

正在和朋友一起搭建无线蒸汽网络、模块化多方块结构以及大型 AE2 系统吗？在 **MintServers** 使用优惠码 **`RAISHXN`** 即可享受无限配置托管 **25% 折扣**。

<div align="center">
  <a href="https://mintservers.com/aff/raishxn">
    <img src="https://raw.githubusercontent.com/Type-Omega/GregTech-Nexus-Addon/main/docs/assets/mintservers-banner.png" alt="MintServers Official Partner - 25% OFF with code RAISHXN" />
  </a>
</div>

---

## GTNA 正在构建什么

GregTech Nexus Addon 将 **Minecraft 1.20.1 的 GregTech CEu Modern** 拓展为一条连贯的进度线，
从蒸汽与液压工业一路延伸至大型工业加工与终局巨型机器。它把各类格雷科技项目中的精选多方块结构与机制
引入现代版本，并将结构、配方、接口与自动化适配到 GTCEu 7.5.3 与 AE2。

我们的目标是打造一个协调一致的模组，而非拼凑机器的合集：无线蒸汽网络服务前期工厂；液压组件赋予蒸汽更广泛的生产用途；
模块化多方块结构与 Nexus Structure Terminal 让大型建造更易于管理；ME Pattern Buffer 则将这些机器接入自动合成。
所有移植内容均在游戏内标注来源致谢。

对于后续移植的 GT: Not Leisure (GTNL) 多方块结构，GTNA 以 GTNL 作为结构与行为参考。若存在对应的 Modernity-GTNH 纹理且许可允许使用，
移植版本将采用该现代视觉风格。资产来源与许可信息均记录在 [Third-Party Notices](THIRD_PARTY_NOTICES.md) 中。

## 当前功能

- **无线蒸汽：** 输入与输出仓、网络平衡与流量监控，以及可选的客户端 HUD。
- **蒸汽与液压工业：** 大型蒸汽机器、液压制造以及专用多方块结构（如 Steam Elevator 及其模块）。
- **模块化电力机器：** 附属结构可为电力高炉（Electric Blast Furnace）和液化炉（Liquefaction Furnace）等机器增加仓室。
- **Nexus Structure Terminal：** 预览并建造多方块结构及其已注册模块。
- **AE2 集成：** 支持多配方模式的 ME Pattern Buffer 与更大型的处理系统。

[公开路线图](https://type-omega.github.io/GregTech-Nexus-Addon/roadmap/)记录了已实现的系统、当前游戏内验证情况以及后续优先级。开发中的功能在正式发布前可能会发生变化。

## 版本与依赖

当前开发目标为 **Minecraft 1.20.1**、**Forge 47.4**、**GTCEu 7.5.3**，并需要
**[TypeOmega Lib](https://github.com/Type-Omega/TypeOmega-Lib)** 0.9.14 或更高版本。此检出版本使用的确切依赖版本请参见
[gradle.properties](gradle.properties) 与 [build.gradle](build.gradle)。可在
[GitHub Releases](https://github.com/Type-Omega/GregTech-Nexus-Addon/releases) 下载构建版本。

## 来源、授权与许可证

GTNA 自研代码采用 **LGPLv3** 许可。移植的代码与美术资产保留其原有许可证；GTNA 的许可证不会取而代之。
GTNA 使用的 GTO 资产包含 **CC BY-NC-SA 4.0** 内容，因此在包含这些资产期间，合并分发版为**非商业性**。

| 来源 | GTNA 使用的内容 | 授权依据 |
|---|---|---|
| GregTech Odyssey / GTOCore | 多方块结构机制、配方与部分资产 | LGPLv3 代码；CC BY-NC-SA 4.0 原创资产，应 GTO 团队要求注明出处 |
| GTO Extended Platform Presets | 平台预设 | 获得 GTO 团队明确授权 |
| GT: Not Leisure | 多方块结构与部分控制器覆盖层 | 获得明确授权并标注来源 |
| Twist Space Technology | Eye of Wood 结构 | 获得明确授权；应要求在游戏中标注来源 |
| GTLCore 与 GTLsupb | 部分机器与样板总成（pattern-buffer）行为 | 遵循原许可证并按声明标注来源 |
| Modernity-GTNH | 部分现代纹理 | CC BY-NC-SA 4.0；另行提交的授权请求正在等待回复 |

确切路径、许可证细节与待确认授权请求请参见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。GTNA 通过 `GTNASources` 的 tooltip 为移植机器标注来源。
