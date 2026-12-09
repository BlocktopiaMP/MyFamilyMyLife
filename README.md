# MyFamilyMyLife (MFML)

**MyFamilyMyLife** is a social interaction and lineage management plugin for **Spigot/Paper 1.21** servers. It allows players to form families, marry, adopt children, and build a complete genealogical tree, with persistent YAML, MySQL or MongoDB storage.

---

## Features

* **Family System:** Create and manage your own family with a custom name.
* **Marriage System:** Propose to other players or hold formal ceremonies officiated by administrators.
* **Lineage and Adoption:** Adopt other players to expand your family tree.
* **Genealogical Tree:** View parents, partners, and children with a single command.
* **Social Interactions:** Kiss command with visual heart particle effects.
* **Security:** All critical actions (kissing, adopting, marrying) require consent from both parties.
* **Persistence:** YAML (compatible with existing `families.yml`), MySQL or MongoDB, with conversion and backups.

---

## Commands

### Player Commands

| Command            | Description                                                |
|--------------------|------------------------------------------------------------|
| `/tree`            | Displays your family tree (Parents, Spouse, and Children). |
| `/marry <player>`  | Sends a marriage proposal to another player.               |
| `/divorce`         | Ends the matrimonial bond with your current partner.       |
| `/adopt <player>`  | Sends a request to adopt a player as your child.           |
| `/kiss <player>`   | Sends a kiss request (generates heart particles).          |
| `/accept`          | Accepts any pending request (Marriage, Adoption, or Kiss). |
| `/lang <pt,en,es>` | Change the plugin language (Portuguese, English, Spanish.  |

### Administrator Commands

| Command            | Description |
|--------------------| --- |
| `/marry <p1> <p2>` | Starts an official marriage ceremony between two players. Requires both players to type "YES" in chat to finalize. |

---

## Permissions

* **`mfml.admin`**: Allows performing official ceremonies and managing administrative functions.
* *Default: OP (Operators).*



---

## Administrative Ceremony Workflow

When an admin uses `/marry <player1> <player2>`, the plugin initiates a formal sequence:

1. A ceremony start message is sent to the couple and the administrator.
2. The plugin monitors the private chat of both players.
3. Both players must type **"YES"** in the chat to confirm.
4. Once both have confirmed, the marriage is broadcast server-wide with sound effects and particles.

---

## Installation

1. Download the plugin `.jar` file.
2. Place it in the `/plugins` folder of your **Spigot** or **Paper 1.21** server.
3. Restart the server.
4. The `families.yml` file will be automatically generated in the `/plugins/MyFamilyMyLife/` directory.

---

> Developed by **Iago Dórea** to [Blocktopia Server <3](https://discord.gg/mportal)

---


## Armazenamento e conversao

O padrao continua sendo `yaml` para carregar instalacoes existentes sem alterar os dados.
O `config.yml` e criado na primeira inicializacao. Para migrar o `families.yml` antigo:

1. Inicie com `storage.type: yaml` e confira suas familias.
2. Preencha `storage.mysql` ou `storage.mongodb` no `config.yml`. Para MySQL, crie previamente o banco e um usuario com permissoes CREATE, SELECT, INSERT e UPDATE. A tabela e criada pelo plugin.
3. Execute `/familiaadmin converter mysql` ou `/familiaadmin converter mongodb` no console ou com `mfml.admin`.
4. O comando recarrega as credenciais, exige um destino vazio, grava um backup em `plugins/MyFamilyMyLife/backups/`, copia e verifica os dados e so entao atualiza `storage.type` e troca o armazenamento ativo. Nao exige reinicio.

Conversoes funcionam entre quaisquer dois dos tres formatos: `yaml`, `mysql`, `mongodb`.
A origem e preservada. Para voltar a YAML depois de uma migracao, mova o antigo `families.yml`
para um backup antes de executar `/familiaadmin converter yaml`; ele nao e sobrescrito pelo conversor.
O mesmo vale para bancos anteriormente utilizados: arquive o conteudo ou use outro banco vazio.
Nao altere somente `storage.type` esperando uma migracao automatica: isso seleciona o banco existente.
Um destino parcialmente gravado apos uma falha de verificacao deve ser inspecionado/arquivado antes de tentar novamente.

O formato de dados tem `schema-version: 1`. O YAML antigo sem versao e aceito.
Familias, lideres, membros, parceiros, pais, filhos, idiomas e campos adicionais sao preservados.
MySQL guarda o snapshot YAML completo em `mfml_snapshot` (id 1, coluna `payload` LONGTEXT);
MongoDB guarda o mesmo snapshot na colecao `mfml_snapshot` (documento `_id: families`).
Cada salvamento substitui atomicamente um snapshot inteiro, evitando relacionamentos gravados pela metade.
Nao ha tabelas relacionais normalizadas nem sincronizacao entre servidores: use apenas uma instancia
escritora por banco/arquivo. O acesso ao banco e sincrono e pode afetar os ticks em conexoes lentas;
esta implementacao e destinada a bases pequenas e bancos proximos ao servidor.
MongoDB limita o snapshot a 15 MiB antes do envio para respeitar o limite de documento BSON.
Os drivers sao incluidos no JAR. Configure TLS/autenticacao nas URLs conforme seu ambiente.

Se o armazenamento configurado falhar na inicializacao, o plugin e desativado sem trocar silenciosamente
para YAML. Para restaurar um backup: pare o servidor, arquive os dados atuais, copie o backup para
`families.yml`, configure `storage.type: yaml` e reinicie. Depois converta para um banco vazio, se necessario.

## Membros offline e moderacao

- `/f remover <nome>`: o lider remove um membro da propria familia, online ou offline; nao remove a si mesmo.
- `/deserdar <nome>`: tambem funciona offline, usando os filhos ja registrados.
- O plugin guarda o nome no login. Membros antigos sem nome conhecido aparecem como "Nome desconhecido" ate entrarem.
- A staff e o console podem usar `/familiaadmin remover <familia> <nome>` com a permissao `mfml.admin`.
- Remover da familia limpa a associacao e a lista de membros; nao apaga casamento ou genealogia.
  Deserdar tambem remove a relacao pai/filho correspondente, mantendo as outras relacoes existentes.
- `/familiaadmin` (alias `/fadmin`), permissao `mfml.admin` (padrao OP): abre uma chest UI paginada.
  Selecione uma familia e um membro para remover ou transferir lideranca; a tela de familia permite exclui-la.
  Todas essas alteracoes pedem confirmacao na interface. Para remover um lider pela interface, transfira primeiro a lideranca.
- A interface bloqueia movimentacao de itens, valida a permissao a cada acao e registra as alteracoes no console.
- O console pode executar conversoes, mas a interface exige um jogador.

## Build e validacao

Requer Java 21 e Maven. Execute `mvn clean verify`; o JAR com os drivers fica em
`target/myfamilymylife-1.21.8.jar` (nao use o arquivo `original-...`).
Os testes cobrem migracao/backup/verificacao de snapshots, destinos preenchidos, dados invalidos,
persistencia de remocoes offline, deserdacao, lideranca e resolucao por nome/UUID.

Validacao manual antes de producao: em um Spigot/Paper 1.21.8 de teste, use uma copia do YAML real,
converta YAML -> MySQL -> MongoDB -> YAML usando destinos vazios, reinicie e compare familias,
casamentos e genealogia. Teste a UI com mais de 45 familias/membros, membros offline, cancelamento,
remocao de permissao enquanto o menu esta aberto, shift-click, arraste e teclas da hotbar.
Os testes unitarios nao substituem esse teste com servidores MySQL/MongoDB e Minecraft reais.
