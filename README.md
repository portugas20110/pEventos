# pEventos

Painel completo de eventos para servidores Minecraft (Paper 1.20+), com sistema de regras, times, cooldown, arena, kits, whitelist, integração com LuckPerms e modo pronto Pillar Tower.

[![Java](https://img.shields.io/badge/Java-17+-orange.svg)](https://www.java.com/)
[![PaperMC](https://img.shields.io/badge/Paper-1.20.1+-blue.svg)](https://papermc.io/)
[![Maven](https://img.shields.io/badge/Build-Maven-yellow.svg)](https://maven.apache.org/)

---

## 📋 Índice

- [Sobre o projeto](#sobre-o-projeto)
- [Principais funcionalidades](#principais-funcionalidades)
- [Modo Pillar Tower](#modo-pillar-tower)
- [Comandos](#comandos)
- [Permissões](#permissões)
- [Arquivos de configuração](#arquivos-de-configuração)
- [Menus da GUI](#menus-da-gui)
- [Como instalar](#como-instalar)
- [Como compilar](#como-compilar)
- [Dependências](#dependências)
- [Estrutura do código](#estrutura-do-código)
- [Licença](#licença)

---

## 🎮 Sobre o projeto

O **pEventos** é um plugin completo de gerenciamento de eventos para servidores Minecraft. Ele oferece um painel gráfico interativo (GUI) com diversos módulos para facilitar a organização de eventos PvP, minijogos e atividades no servidor.

Desenvolvido em Java com a API PaperMC, é compatível com servidores 1.20.1+ e foi testado em Paper 1.21.11.

---

## ✨ Principais funcionalidades

### 📜 Sistema de Regras (16 regras togláveis)
Divididas em 4 categorias:
- **Combate:** PvP, dano de mobs, fogo/lava, queda
- **Sobrevivência:** fome, regeneração natural, afogamento, manter inventário ao morrer
- **Construção:** quebrar blocos, colocar blocos, interagir, explosões
- **Ambiente:** clima, spawn de mobs naturais, dropar itens, chat, movimento

Cada regra pode ser ativada/desativada individualmente via GUI. Valem apenas no mundo do evento.

### 👥 Times
Times automáticos Azul e Vermelho com armadura colorida, bloqueio de fogo-amigo e divisão aleatória dos jogadores online.

### ⏱️ Cooldown
Contagem regressiva com **BossBar** ou **Título** (configurável no `config.yml`). Tempo personalizável com presets (30s, 60s, 120s, etc.).

### 🚪 Entrada / Whitelist
Controle de quem pode entrar no mundo do evento. Whitelist temporária com opção de kick ao remover.

### 📍 Spawn do evento
Definir, ir para e teleportar todos para o spawn do evento.

### 👻 Espectador
Definir local para eliminados e teleportar jogadores para assistir.

### 💀 Morte (Eliminação)
Ação ao morrer: espectador ou kick.

### 🎒 Kits
Salvar kits do inventário completo (incluindo armadura e mão secundária), entregar a um jogador ou a todos, editar, renomear, apagar.

### 🏗️ Arena
Criar arena automática com bloco, largura e altura escolhidos. Suporte a teto, chão e teto de barreira invisível.

### 🔑 Acesso (LuckPerms)
Dar/remover permissão de acesso ao painel para jogadores ou grupos via LuckPerms.

### 📢 Anunciar
Enviar mensagem colorida para todos os jogadores do servidor (suporte a cores HEX `#RRGGBB`).

### 🛠️ Utilidades
Esconder jogadores e nicks, barra de localização, whitelist temporária, limpeza de entidades.

### 📋 Whitelist Temporária
Permitir jogadores temporariamente para entrar no evento.

### 👹 Entidades
Controlar quais entidades spawnam no evento (apenas evento, todos ou itens).

### 🎤 Voz (Simple Voice Chat)
Silenciar/liberar voz no evento.

### 🛡️ Barreira
Barreira do mapa com encolhimento automático ou manual, dano fora da zona, backup e restauração da área.

### 🏆 Modo Pillar Tower
Modo pronto de Pillar Tower com 4 ações de morte configuráveis.

---

## 🏆 Modo Pillar Tower (Pilares)

O modo mais avançado do plugin. Leva jogadores do mundo do evento para uma arena de pilares de bedrock.

### Como funciona:

1. **Início:** Puxa jogadores online no mundo do evento (OPs/Staff são puxados como espectadores, **não contam e não podem vencer**)
2. **Congelamento:** Todos são congelados nos pilares de bedrock
3. **Contagem:** `1 2 3 4 5` com som e título, seguido de **BOA SORTE**
4. **Descongelamento:** Após 5 segundos, jogadores são liberados e recebem um item aleatório a cada segundo
5. **Morte:** Configurável (veja abaixo)
6. **Vencedor:** Último jogador vivo é anunciado no chat e com título para todos: `X venceu o Evento!`
7. **Parar:** Restaura pilares, barreira, PvP e modos de jogo da staff

### Ações de morte:

| Ação | Comportamento |
|------|--------------|
| `pilar` | Jogador volta ao próprio pilar, continua no jogo |
| `espectador` | Jogador eliminado vira espectador acima da arena |
| `evento` | Jogador eliminado volta ao mundo do evento |
| `lobby` | Jogador eliminado volta ao spawn de fora |

### Comandos do modo:

```
/evento modos pilares iniciar
/evento modos pilares parar
/evento modos pilares mundo <nome>
/evento modos pilares morte <pilar|espectador|evento|lobby>
```

---

## 💻 Comandos

Todos via `/evento` (aliases: `/eventos`, `/event`):

| Comando | Descrição |
|---------|-----------|
| `menu` | Abre o painel principal |
| `times <ativar\|desativar\|sortear>` | Gerencia times |
| `cooldown <segundos\|parar>` | Inicia/para o cooldown |
| `entrada <abrir\|fechar>` | Abre/fecha a entrada do evento |
| `spawn <definir\|ir\|todos>` | Gerencia spawn do evento |
| `espectador <definir\|ir>` | Gerencia local dos eliminados |
| `morte <espectador\|kick>` | Ação de morte normal |
| `kit <menu\|listar\|criar\|dar\|editar\|renomear\|apagar>` | Gerencia kits |
| `arena <menu\|bloco\|tamanho\|teto\|chao\|teto-barreira\|criar\|remover\|info>` | Gerencia arena |
| `acesso <dar\|remover> <jogador>` | Gerencia acesso ao painel |
| `acesso grupo <dar\|remover> <grupo>` | Gerencia acesso por grupo |
| `anunciar [cor\|mensagem]` | Envia anúncio colorido |
| `utilidades` | Menu de utilidades |
| `esconder <todos\|nicks>` | Esconde jogadores/nicks |
| `barra` | Liga/desliga barra de localização |
| `whitelist <menu\|permitir\|remover\|limpar>` | Whitelist temporária |
| `entidades <evento\|todos\|itens>` | Controla entidades |
| `voz <silenciar\|liberar>` | Gerencia voz do evento |
| `barreira <menu\|definir\|diminuir\|aumentar\|tamanho\|minimo\|auto\|resetar\|restaurar\|info>` | Barreira do mapa |
| `modos pilares <iniciar\|parar\|mundo\|morte>` | Modos de evento |
| `curar` | Cura todos os participantes |
| `tpall` | Teleporta todos para você |
| `limpar` | Limpa inventários |
| `revive <jogador\|todos>` | Revive eliminados |
| `vivos` | Lista jogadores vivos |
| `resetar` | Reseta todo o evento |
| `reload` | Recarrega configurações |

---

## 🔐 Permissões

Todas têm `default: op`.

| Permissão | Descrição |
|-----------|-----------|
| `eventos.admin` | Acesso total (herda todas as outras) |
| `eventos.painel` | Abrir o painel `/evento` |
| `eventos.regras` | Alterar regras do evento |
| `eventos.times` | Ativar/desativar/sortear times |
| `eventos.cooldown` | Iniciar/parar cooldown |
| `eventos.entrada` | Abrir/fechar entrada |
| `eventos.gerir` | Curar, teleportar, spawn, eliminação, reviver, resetar |
| `eventos.arena` | Criar/configurar/remover arena |
| `eventos.kits` | Criar/entregar/editar/apagar kits |
| `eventos.acesso` | Dar/remover acesso via LuckPerms |
| `eventos.anunciar` | Anunciar evento |
| `eventos.barreira` | Definir/diminuir barreira |
| `eventos.modos` | Configurar/iniciar modos (Pillar Tower) |
| `eventos.utilidades` | Esconder jogadores/nicks, limpar entidades |
| `eventos.voz` | Falar quando voz está silenciada |
| `eventos.reload` | Recarregar configurações |
| `eventos.bypass` | Ignorar regras quando desativadas |

---

## 📄 Arquivos de configuração

| Arquivo | Descrição |
|---------|-----------|
| `config.yml` | Configurações principais (mundo-evento, cooldown, barreira, modos, etc.) |
| `menus.yml` | Textos, materiais e descrições dos menus GUI |
| `mensagens.yml` | Todas as mensagens com suporte a placeholders e cores HEX `#RRGGBB` |
| `plugin.yml` | Definição do comando `/evento` e todas as permissões |
| `modos.yml` | Criado automaticamente (configurações do modo pilares) |
| `barreira.yml` | Criado automaticamente (configurações da barreira) |
| `data.yml` | Criado automaticamente (estado das regras, times, etc.) |

### Valor padrão importante:

```yaml
mundo-evento: "eventos"
```

O mundo do evento deve existir no servidor.

---

## 🖥️ Menus da GUI

| Menu | Título | Slots | Descrição |
|------|--------|-------|-----------|
| Principal | §8Painel de Eventos | 54 | Menu principal com todos os módulos |
| Regras | §8Eventos » Regras | 36 | 12 regras togláveis + ativar/desativar todas |
| Times | §8Eventos » Times | - | Ativar/desativar/sortear times |
| Cooldown | §8Eventos » Cooldown | 36 | Iniciar/parar, presets, alternar BossBar/Título |
| Jogadores | §8Eventos » Jogadores | - | Curar, teleportar, eliminação |
| Spawn | §8Eventos » Spawn do evento | - | Definir/ir/todos |
| Arena | §8Eventos » Arena | - | Criar/remover/info |
| Kits | §8Eventos » Kits | 54 | Lista de kits, criar, entregar |
| Reviver | §8Eventos » Reviver jogador | - | Reviver eliminados |
| Barreira | §8Eventos » Barreira do mapa | 45 | Definir/diminuir/aumentar/auto/resetar/restaurar |
| Barreira Config | §8Eventos » Ajustes da barreira | - | Ajustes avançados da barreira |
| Utilidades | §8Eventos » Utilidades | - | Esconder, barra, limpeza |
| Whitelist | §8Eventos » Whitelist temporária | - | Permitir/remover/limpar |
| Modos | §8Eventos » Modos | - | Acesso ao modo Pillar Tower |
| Pilares | §8Eventos » Pilares (Pillar Tower) | - | Mundo/altura/espacamento/intervalo/morte/iniciar/parar/info |
| Mundo do Modo | §8Eventos » Mundo do modo | - | Selecionar mundo dos pilares |

---

## 📦 Como instalar

1. Baixe o JAR mais recente das [Releases](https://github.com/portugas20110/pEventos/releases) ou compile você mesmo.
2. Coloque o arquivo `pEventos-1.0.0.jar` na pasta `plugins/` do seu servidor.
3. Reinicie o servidor.
4. Configure o `mundo-evento` no `config.yml` com o nome exato do seu mundo de eventos.
5. Recarregue o servidor ou use `/evento reload`.

---

## 🔧 Como compilar

### Pré-requisitos
- Java 17+ (testado com Java 25)
- Maven

### Comando de build:

```bash
mvn -o -q -DskipTests clean package
```

O JAR será gerado em: `target/pEventos-1.0.0.jar`

---

## 📦 Dependências

### Obrigatórias
- Java 17+
- PaperMC API 1.20.1+ (compatível com 1.20.1, 1.21.x)

### Opcionais (softdepend)
- **LuckPerms** - Sistema de acesso ao painel
- **Multiverse-Core** - Suporte a múltiplos mundos
- **Simple Voice Chat** - Controle de voz no evento

---

## 🗂️ Estrutura do código

```
src/main/java/com/exemplo/peventos/
├── PEventos.java                 # Classe principal do plugin
├── command/
│   └── EventoCommand.java        # Comando /evento e tab-complete
├── config/
│   ├── MenuConfig.java           # Leitura de menus.yml
│   ├── MessageManager.java       # Gerenciador de mensagens
│   └── YamlFile.java             # Utilitário YAML
├── data/
│   └── EventoState.java          # Estado do evento (regras, times, etc.)
├── gui/
│   ├── BaseMenu.java             # Classe base dos menus
│   ├── MainMenu.java             # Menu principal
│   └── submenu/                  # Menus de cada módulo
├── listener/
│   ├── AnuncioListener.java
│   ├── EntidadeListener.java
│   ├── EntradaListener.java
│   ├── EntradaMundoListener.java
│   ├── MenuListener.java
│   ├── PesquisaListener.java
│   ├── PlayerListener.java       # Morte, respawn, entrada/saída
│   └── RulesListener.java        # Aplicação das regras
├── manager/
│   ├── AcessoManager.java
│   ├── AnuncioManager.java
│   ├── ArenaManager.java
│   ├── BarreiraManager.java
│   ├── BarreiraBackupManager.java
│   ├── CooldownManager.java
│   ├── EntradaManager.java
│   ├── KitManager.java
│   ├── LimpezaManager.java
│   ├── ModoManager.java          # Modo Pillar Tower
│   ├── PesquisaManager.java
│   ├── PlayerManager.java
│   ├── TimeManager.java
│   ├── VisibilidadeManager.java
│   └── WhitelistManager.java
└── model/
    ├── DeathAction.java
    ├── EventoOption.java         # Enum das 16 regras
    ├── EventoTeam.java
    ├── Kit.java
    └── ModoDeathAction.java      # Ações de morte do Pillar Tower
```

---

## 📄 Licença

Este projeto está sob a licença MIT. Você é livre para usar, modificar e distribuir, desde que mantenha os créditos ao autor original.

---

## 🤝 Contribuição

Contribuições são bem-vindas! Sinta-se à vontade para abrir issues e pull requests.

---

**Desenvolvido com ❤️ para a comunidade Minecraft.**
