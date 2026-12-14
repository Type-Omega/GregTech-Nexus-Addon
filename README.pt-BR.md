<div align="center">
  <img src="./docs/assets/logo.gif" width="225" height="225" alt="GregTech Nexus Addon logo">
  <h1>GregTech Nexus Addon</h1>
  <p><a href="README.md">English</a> · <strong>Português</strong> · <a href="README.zh-CN.md">中文</a></p>
  <p><strong>The Nexus of Steam & Steel</strong></p>
  <p>
    <a href="https://github.com/raishxn/GregTech-Nexus-Addon/releases">Releases</a> ·
    <a href="https://type-omega.github.io/GregTech-Nexus-Addon/">Wiki</a> ·
    <a href="https://type-omega.github.io/GregTech-Nexus-Addon/roadmap/">Roadmap</a> ·
    <a href="./THIRD_PARTY_NOTICES.md">Créditos e permissões</a> ·
    <a href="https://discord.gg/TW5vugknk5">Discord</a>
  </p>
</div>

## 🚀 Hospede sua fábrica do GTNA

Construindo redes de vapor sem fio, multiblocks modulares e grandes sistemas de AE2 com amigos? Use o código **`RAISHXN`** na **MintServers** para **25% DE DESCONTO** em hospedagem ilimitada.

<div align="center">
  <a href="https://mintservers.com/aff/raishxn">
    <img src="https://raw.githubusercontent.com/Type-Omega/GregTech-Nexus-Addon/main/docs/assets/mintservers-banner.png" alt="MintServers Official Partner - 25% OFF with code RAISHXN" />
  </a>
</div>

---

## O que o GTNA está construindo

O GregTech Nexus Addon expande o **GregTech CEu Modern para Minecraft 1.20.1** em uma progressão conectada
que vai de vapor e hidráulica ao processamento industrial e grandes máquinas de endgame. Ele
traz multiblocks e mecânicas selecionadas de projetos de GregTech para o jogo moderno, adaptando
suas estruturas, receitas, interfaces e automação ao GTCEu 7.5.3 e ao AE2.

O objetivo é um mod coerente, em vez de uma coleção de máquinas copiadas: uma rede de vapor sem fio
atende às primeiras fábricas; componentes hidráulicos dão ao vapor um papel maior na produção; multiblocks
modulares e o Nexus Structure Terminal tornam grandes construções gerenciáveis; e ME Pattern Buffers
conectam essas máquinas ao autocrafting. Créditos de origem aparecem no jogo para o conteúdo portado.

Para futuros ports de multiblocks do GT: Not Leisure (GTNL), o GTNA usa o GTNL como referência de
estrutura e comportamento. Quando há uma textura correspondente do Modernity-GTNH disponível e seu uso é
permitido pela licença, o port usa esse estilo visual moderno. A origem dos ativos e o licenciamento estão
registrados em [Third-Party Notices](THIRD_PARTY_NOTICES.md).

## Recursos atuais

- **Vapor sem fio:** hatches de entrada e saída, balanço da rede e monitoramento de fluxo, além de um
  HUD opcional no cliente.
- **Indústria a vapor e hidráulica:** grandes máquinas a vapor, fabricação hidráulica e multiblocks
  especializados como o Steam Elevator e seus módulos.
- **Máquinas elétricas modulares:** estruturas auxiliares podem adicionar hatches a máquinas como o
  Electric Blast Furnace e o Liquefaction Furnace.
- **Nexus Structure Terminal:** visualiza e constrói multiblocks e seus módulos registrados.
- **Integração com AE2:** ME Pattern Buffers com múltiplos modos de receita e sistemas de processamento maiores.

O [roadmap público](https://type-omega.github.io/GregTech-Nexus-Addon/roadmap/) acompanha os sistemas implementados,
a validação atual em jogo e as próximas prioridades. Recursos em desenvolvimento podem mudar antes de uma release.

## Versão e dependências

O desenvolvimento atualmente tem como alvo **Minecraft 1.20.1**, **Forge 47.4**, **GTCEu 7.5.3** e requer
**[TypeOmega Lib](https://github.com/Type-Omega/TypeOmega-Lib)** 0.9.14 ou mais recente. Veja
[gradle.properties](gradle.properties) e [build.gradle](build.gradle) para as versões exatas das dependências usadas
neste checkout. Baixe as builds em
[GitHub Releases](https://github.com/Type-Omega/GregTech-Nexus-Addon/releases).

## Origens, permissões e licenças

O código próprio do GTNA é licenciado sob **LGPLv3**. Código e arte portados mantêm suas licenças originais;
a licença do GTNA não as substitui. Os ativos do GTO usados pelo GTNA incluem material **CC BY-NC-SA 4.0**,
portanto a distribuição combinada é **não comercial** enquanto esses ativos estiverem incluídos.

| Origem | O que o GTNA usa | Base |
|---|---|---|
| GregTech Odyssey / GTOCore | Mecânicas de multiblocks, receitas e ativos selecionados | Código LGPLv3; ativos originais CC BY-NC-SA 4.0, com atribuição solicitada pela equipe do GTO |
| GTO Extended Platform Presets | Presets de plataforma | Permissão explícita da equipe do GTO |
| GT: Not Leisure | Estruturas de multiblocks e overlays de controlador selecionados | Permissão explícita com crédito de origem |
| Twist Space Technology | Estrutura do Eye of Wood | Permissão explícita; crédito de origem em jogo solicitado |
| GTLCore e GTLsupb | Máquinas selecionadas e comportamento de pattern-buffer | Licenças originais e atribuição de origem conforme detalhado nos avisos |
| Modernity-GTNH | Texturas modernas selecionadas | CC BY-NC-SA 4.0; solicitação separada de permissão registrada como pendente |

Veja [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) para caminhos exatos, detalhes de licença e solicitações
de permissão pendentes. O GTNA credita máquinas portadas por meio das tooltips de `GTNASources`.
