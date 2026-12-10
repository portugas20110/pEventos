# pEventos

Painel completo de eventos para servidores Minecraft (Paper 1.20+), com sistema de regras, times, cooldown, arena, kits, whitelist, integracao com LuckPerms e modo pronto Pillar Tower.

> **AVISO:** Este plugin **nao e open source**. E um projeto **pago** e de uso privado. Nao e permitido copiar, distribuir, modificar ou republicar o codigo sem autorizacao expressa do autor.

---

## Indice

- [Sobre o projeto](#sobre-o-projeto)
- [Principais funcionalidades](#principais-funcionalidades)
- [Modo Pillar Tower](#modo-pillar-tower)
- [Comandos](#comandos)
- [Permissoes](#permissoes)
- [Arquivos de configuracao](#arquivos-de-configuracao)
- [Menus da GUI](#menus-da-gui)
- [Como instalar](#como-instalar)
- [Como compilar](#como-compilar)
- [Dependencias](#dependencias)
- [Estrutura do codigo](#estrutura-do-codigo)
- [Licenca](#licenca)

---

## Sobre o projeto

O **pEventos** e um plugin completo de gerenciamento de eventos para servidores Minecraft. Ele oferece um painel grafico interativo (GUI) com diversos modulos para facilitar a organizacao de eventos PvP, minijogos e atividades no servidor.

Desenvolvido em Java com a API PaperMC, e compatível com servidores 1.20.1+ e foi testado em Paper 1.21.11.

---

## Principais funcionalidades

### Sistema de Regras (16 regras toglaveis)
Divididas em 4 categorias:
- Combate: PvP, dano de mobs, fogo/lava, queda
- Sobrevivencia: fome, regeneracao natural, afogamento, manter inventario ao morrer
- Construcao: quebrar blocos, colocar blocos, interagir, explosoes
- Ambiente: clima, spawn de mobs naturais, dropar itens, chat, movimento

Cada regra pode ser ativada/desativada individualmente via GUI. Valem apenas no mundo do evento.

### Times
Times automaticos Azul e Vermelho com armadura colorida, bloqueio de fogo-amigo e divisao aleatoria dos jogadores online.

### Cooldown
Contagem regressiva com BossBar ou Titulo (configuravel no config.yml). Tempo personalizavel com presets (30s, 60s, 120s, etc.).

### Entrada / Whitelist
Controle de quem pode entrar no mundo do evento. Whitelist temporaria com opcao de kick ao remover.

### Spawn do evento
Definir, ir para e teleportar todos para o spawn do evento.

### Espectador
Definir local para eliminados e teleportar jogadores para assistir.

### Morte (Eliminacao)
Acao ao morrer: espectador ou kick.

### Kits
Salvar kits do inventario completo (incluindo armadura e mao secundaria), entregar a um jogador ou a todos, editar, renomear, apagar.

### Arena
Criar arena automatica com bloco, largura e altura escolhidos. Suporte a teto, chao e teto de barreira invisivel.

### Acesso (LuckPerms)
Dar/remover permissao de acesso ao painel para jogadores ou grupos via LuckPerms.

### Anunciar
Enviar mensagem colorida para todos os jogadores do servidor (suporte a cores HEX #RRGGBB).

### Utilidades
Esconder jogadores e nicks, barra de localizacao, whitelist temporaria, limpeza de entidades.

### Whitelist Temporaria
Permitir jogadores temporariamente para entrar no evento.

### Entidades
Controlar quais entidades spawnam no evento (apenas evento, todos ou itens).

### Voz (Simple Voice Chat)
Silenciar/liberar voz no evento.

### Barreira
Barreira do mapa com encolhimento automatico ou manual, dano fora da zona, backup e restauracao da area.

### Modo Pillar Tower
Modo pronto de Pillar Tower com 4 acoes de morte configuraveis.

---

## Modo Pillar Tower (Pilares)

O modo mais avancado do plugin. Leva jogadores do mundo do evento para uma arena de pilares de bedrock.

### Como funciona:

1. Inicio: puxa jogadores online no mundo do evento (OPs/Staff sao puxados como espectadores, nao contam e nao podem vencer)
2. Congelamento: todos sao congelados nos pilares de bedrock
3. Contagem: 1 2 3 4 5 com som e titulo, seguido de BOA SORTE
4. Descongelamento: apos 5 segundos, jogadores sao liberados e recebem um item aleatorio a cada segundo
5. Morte: configuravel (veja abaixo)
6. Vencedor: ultimo jogador vivo e anunciado no chat e com titulo para todos: X venceu o Evento!
7. Parar: restaura pilares, barreira, PvP e modos de jogo da staff

### Acoes de morte:

| Acao | Comportamento |
|------|--------------|
| pilar | Jogador volta ao proprio pilar, continua no jogo |
| espectador | Jogador eliminado vira espectador acima da arena |
| evento | Jogador eliminado volta ao mundo do evento |
| lobby | Jogador eliminado volta ao spawn de fora |

### Comandos do modo:

```
/evento modos pilares iniciar
/evento modos pilares parar
/evento modos pilares mundo <nome>
/evento modos pilares morte <pilar|espectador|evento|lobby>
```

---

## Comandos

Todos via `/evento` (aliases: `/eventos`, `/event`):

| Comando | Descricao |
|---------|-----------|
| menu | Abre o painel principal |
| times <ativar\|desativar\|sortear> | Gerencia times |
| cooldown <segundos\|parar> | Inicia/para o cooldown |
| entrada <abrir\|fechar> | Abre/fecha a entrada do evento |
| spawn <definir\|ir\|todos> | Gerencia spawn do evento |
| espectador <definir\|ir> | Gerencia local dos eliminados |
| morte <espectador\|kick> | Acao de morte normal |
| kit <menu\|listar\|criar\|dar\|editar\|renomear\|apagar> | Gerencia kits |
| arena <menu\|bloco\|tamanho\|teto\|chao\|teto-barreira\|criar\|remover\|info> | Gerencia arena |
| acesso <dar\|remover> <jogador> | Gerencia acesso ao painel |
| acesso grupo <dar\|remover> <grupo> | Gerencia acesso por grupo |
| anunciar [cor\|mensagem] | Envia anuncio colorido |
| utilidades | Menu de utilidades |
| esconder <todos\|nicks> | Esconde jogadores/nicks |
| barra | Liga/desliga barra de localizacao |
| whitelist <menu\|permitir\|remover\|limpar> | Whitelist temporaria |
| entidades <evento\|todos\|itens> | Controla entidades |
| voz <silenciar\|liberar> | Gerencia voz do evento |
| barreira <menu\|definir\|diminuir\|aumentar\|tamanho\|minimo\|auto\|resetar\|restaurar\|info> | Barreira do mapa |
| modos pilares <iniciar\|parar\|mundo\|morte> | Modos de evento |
| curar | Cura todos os participantes |
| tpall | Teleporta todos para voce |
| limpar | Limpa inventarios |
| revive <jogador\|todos> | Revive eliminados |
| vivos | Lista jogadores vivos |
| resetar | Reseta todo o evento |
| reload | Recarrega configuracoes |

---

## Permissoes

Todas tem `default: op`.

| Permissao | Descricao |
|-----------|-----------|
| eventos.admin | Acesso total (herda todas as outras) |
| eventos.painel | Abrir o painel /evento |
| eventos.regras | Alterar regras do evento |
| eventos.times | Ativar/desativar/sortear times |
| eventos.cooldown | Iniciar/parar cooldown |
| eventos.entrada | Abrir/fechar entrada |
| eventos.gerir | Curar, teleportar, spawn, eliminacao, reviver, resetar |
| eventos.arena | Criar/configurar/remover arena |
| eventos.kits | Criar/entregar/editar/apagar kits |
| eventos.acesso | Dar/remover acesso via LuckPerms |
| eventos.anunciar | Anunciar evento |
| eventos.barreira | Definir/diminuir barreira |
| eventos.modos | Configurar/iniciar modos (Pillar Tower) |
| eventos.utilidades | Esconder jogadores/nicks, limpar entidades |
| eventos.voz | Falar quando voz esta silenciada |
| eventos.reload | Recarregar configuracoes |
| eventos.bypass | Ignorar regras quando desativadas |

---

## Arquivos de configuracao

| Arquivo | Descricao |
|---------|-----------|
| config.yml | Configuracoes principais (mundo-evento, cooldown, barreira, modos, etc.) |
| menus.yml | Textos, materiais e descricoes dos menus GUI |
| mensagens.yml | Todas as mensagens com suporte a placeholders e cores HEX #RRGGBB |
| plugin.yml | Definicao do comando /evento e todas as permissoes |
| modos.yml | Criado automaticamente (configuracoes do modo pilares) |
| barreira.yml | Criado automaticamente (configuracoes da barreira) |
| data.yml | Criado automaticamente (estado das regras, times, etc.) |

### Valor padrao importante:

```yaml
mundo-evento: "eventos"
```

O mundo do evento deve existir no servidor.

---

## Menus da GUI

| Menu | Titulo | Slots | Descricao |
|------|--------|-------|-----------|
| Principal | Painel de Eventos | 54 | Menu principal com todos os modulos |
| Regras | Regras | 36 | 12 regras toglaveis + ativar/desativar todas |
| Times | Times | - | Ativar/desativar/sortear times |
| Cooldown | Cooldown | 36 | Iniciar/parar, presets, alternar BossBar/Titulo |
| Jogadores | Jogadores | - | Curar, teleportar, eliminacao |
| Spawn | Spawn do evento | - | Definir/ir/todos |
| Arena | Arena | - | Criar/remover/info |
| Kits | Kits | 54 | Lista de kits, criar, entregar |
| Reviver | Reviver jogador | - | Revive eliminados |
| Barreira | Barreira do mapa | 45 | Definir/diminuir/aumentar/auto/resetar/restaurar |
| Barreira Config | Ajustes da barreira | - | Ajustes avançados da barreira |
| Utilidades | Utilidades | - | Esconder, barra, limpeza |
| Whitelist | Whitelist temporaria | - | Permitir/remover/limpar |
| Modos | Modos | - | Acesso ao modo Pillar Tower |
| Pilares | Pilares (Pillar Tower) | - | Mundo/altura/espacamento/intervalo/morte/iniciar/parar/info |
| Mundo do Modo | Mundo do modo | - | Selecionar mundo dos pilares |

---

## Como instalar

1. Baixe o JAR mais recente das [Releases](https://github.com/portugas20110/pEventos/releases) ou compile voce mesmo.
2. Coloque o arquivo `pEventos-1.0.0.jar` na pasta `plugins/` do seu servidor.
3. Reinicie o servidor.
4. Configure o `mundo-evento` no `config.yml` com o nome exato do seu mundo de eventos.
5. Recarregue o servidor ou use `/evento reload`.

---

## Como compilar

### Pré-requisitos
- Java 17+ (testado com Java 25)
- Maven

### Comando de build:

```bash
mvn -o -q -DskipTests clean package
```

O JAR sera gerado em: `target/pEventos-1.0.0.jar`

---

## Dependencias

### Obrigatorias
- Java 17+
- PaperMC API 1.20.1+ (compatível com 1.20.1, 1.21.x)

### Opcionais (softdepend)
- LuckPerms - Sistema de acesso ao painel
- Multiverse-Core - Suporte a multiplos mundos
- Simple Voice Chat - Controle de voz no evento

---

## Estrutura do codigo

```
src/main/java/com/exemplo/peventos/
├── PEventos.java                 # Classe principal do plugin
├── command/
│   └── EventoCommand.java        # Comando /evento e tab-complete
├── config/
│   ├── MenuConfig.java           # Leitura de menus.yml
│   ├── MessageManager.java       # Gerenciador de mensagens
│   └── YamlFile.java             # Utilitario YAML
├── data/
│   └── EventoState.java          # Estado do evento (regras, times, etc.)
├── gui/
│   ├── BaseMenu.java             # Classe base dos menus
│   ├── MainMenu.java             # Menu principal
│   └── submenu/                  # Menus de cada modulo
├── listener/
│   ├── AnuncioListener.java
│   ├── EntidadeListener.java
│   ├── EntradaListener.java
│   ├── EntradaMundoListener.java
│   ├── MenuListener.java
│   ├── PesquisaListener.java
│   ├── PlayerListener.java       # Morte, respawn, entrada/saida
│   └── RulesListener.java        # Aplicacao das regras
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
    └── ModoDeathAction.java      # Acoes de morte do Pillar Tower
```

---

## Licenca

Este projeto esta sob a licenca MIT. Voce e livre para usar, modificar e distribuir, desde que mantenha os creditos ao autor original.

---

## Licenca e uso

Este plugin e pago e de uso privado. Nao e permitido copiar, distribuir, modificar ou republicar o codigo sem autorizacao expressa do autor.

O mesmo se aplica ao plugin **pKits**: tambem nao e open source, e pago e de uso privado. Nao e permitido copiar, distribuir, modificar ou republicar sem autorizacao.

Todos os direitos reservados.

