![SosDesk, central de chamados de suporte técnico. Marca branca e violeta e um headset sobre fundo azul-marinho.](docs/assets/banner.svg)

# Menos burocracia. Mais soluções.

O **SosDesk** organiza pedidos de suporte de pequenas empresas. Quem precisa de ajuda registra o problema e acompanha o que acontece. Quem atende encontra os chamados em uma fila, assume um registro e deixa a solução no histórico.

[Conheça as telas](#conheça-o-sosdesk) · [Rode a demo](#coloque-o-sosdesk-para-funcionar) · [Explore o banco](#onde-os-dados-ficam) · [Leia o diário](DEVLOG.md)

## Por que o SosDesk existe?

“Minha internet caiu” é o começo de um chamado. O suporte ainda precisa saber quem está sem acesso, quantas pessoas foram afetadas e o que já foi feito. Se a conversa fica espalhada por mensagens, fica difícil descobrir quem assumiu o atendimento ou recuperar a solução depois. O SosDesk reúne essas informações em um registro com número, responsável e histórico.

## O que dá para fazer hoje

| Para quem abre o chamado | Para quem atende |
| --- | --- |
| **Registrar o problema** com categoria, descrição, quantidade de pessoas afetadas e imagem opcional. O setor vem do cadastro. | **Organizar a fila** com filtros por status, categoria, prioridade, setor, funcionário ou data. A busca aceita número do chamado ou nome do solicitante. |
| **Acompanhar os próprios chamados** em três estados, com detalhes, imagens e horário das alterações. | **Assumir e concluir um chamado** com descrição da solução e evidência opcional. Cada chamado em atendimento tem um responsável. |
| **Consultar a solução** e o tempo entre a abertura e a conclusão. | **Convidar outro atendente** por e-mail, com código de uso único e validade de 24 horas. |

As quatro categorias são **Hardware**, **Software**, **Internet** e **Acesso e permissões**. A regra de prioridade da demo é simples. De 1 a 9 pessoas afetadas, o chamado fica **NORMAL**. A partir de 10, fica **URGENTE**.

## Conheça o SosDesk

As imagens abaixo foram renderizadas a partir dos componentes da aplicação Java Swing, com um banco demonstrativo e dados fictícios.

### Do lado do funcionário

O formulário reúne categoria, setor e descrição. A pessoa pode conferir a prévia da imagem antes de registrar o chamado.

[![Tela real de abertura de chamado no SosDesk, com Internet selecionada, setor RH e 10 funcionários afetados.](docs/assets/funcionario.png)](docs/assets/funcionario.png)

### Do lado do suporte

A fila mostra a prioridade e a situação de cada chamado. O atendente pode filtrar os registros e abrir os detalhes do caso selecionado.

[![Fila de atendimento do SosDesk com filtros, três chamados fictícios e um chamado urgente selecionado.](docs/assets/atendente.png)](docs/assets/atendente.png)

## O caminho de um chamado

```mermaid
flowchart LR
    accTitle: Fluxo de atendimento do SosDesk
    accDescr: O funcionário abre um chamado. Um atendente assume, registra a solução e encerra o atendimento. O funcionário consulta o resultado no histórico.
    A["Funcionário abre o chamado"] --> B["Aguardando atendimento"]
    B -->|Atendente assume| C["Em atendimento"]
    C -->|Responsável confirma a solução| D["Resolvido"]
    D --> E["Funcionário consulta a solução"]
```

O sistema registra quem mudou o status e quando. Se dois atendentes tentarem assumir o mesmo chamado, uma atualização condicional no banco permite que apenas um deles consiga.

## Por trás do código

![Tecnologias principais, Java 21 ou superior, Swing e SQLite.](docs/assets/tecnologias.svg)

- **Java e Swing** mantêm a interface desktop e reaproveitam as regras do exercício original. O formulário e a resolução usam a mesma validação de imagens.
- **SQLite JDBC** mantém usuários, chamados e anexos em um arquivo local. Chaves estrangeiras e transações ligam o chamado, suas imagens e as mudanças de status.
- **BCrypt** protege as senhas. Os serviços Java verificam sessão, perfil e vínculo com o chamado antes de permitir o acesso a registros ou imagens.
- **Maven Wrapper e JUnit 5** dão o mesmo ponto de partida para compilar e testar o projeto. O código segue organizado em telas, serviços e persistência, no mesmo processo.

## Coloque o SosDesk para funcionar

Você precisa de **JDK 21 ou superior**, uma sessão gráfica e conexão para baixar o Maven e as dependências na primeira execução. Na raiz do repositório, confira `java -version` e `javac -version` e prepare o projeto:

```bash
./mvnw package dependency:copy-dependencies -DincludeScope=runtime
```

### Experimente os dois perfis

Use um arquivo SQLite separado e vazio para a demonstração. No Linux ou macOS, rode no mesmo terminal:

```bash
export SOSDESK_DB_PATH="$PWD/dados-locais/demo.sqlite3"
export SOSDESK_EMAIL_DOMAIN=empresa.example
java -cp 'target/classes:target/dependency/*' ComandosLocais demo
java -cp 'target/classes:target/dependency/*' SosDeskInterface
```

A carga cria **três funcionários fictícios de setores diferentes, dois atendentes e chamados nos três estados**. As senhas aleatórias aparecem no terminal durante a criação. Guarde-as só para uso local. Para reabrir o mesmo banco, mantenha a configuração e execute apenas a última linha.

1. Entre como `ana.rh@empresa.example` e abra um chamado de Internet com 10 pessoas afetadas.
2. Saia e entre como `luna.suporte@empresa.example`. Busque pelo número do chamado, assuma o atendimento e registre uma solução.
3. Volte à conta de Ana para consultar a conclusão. Entre como outro funcionário para conferir que ele vê somente os próprios chamados.

<details>
<summary>Comandos para Windows PowerShell</summary>

```powershell
.\mvnw.cmd package dependency:copy-dependencies '-DincludeScope=runtime'
$env:SOSDESK_DB_PATH = Join-Path $PWD 'dados-locais/demo.sqlite3'
$env:SOSDESK_EMAIL_DOMAIN = 'empresa.example'
java -cp 'target/classes;target/dependency/*' ComandosLocais demo
java -cp 'target/classes;target/dependency/*' SosDeskInterface
```

</details>

<details>
<summary>Rodar os testes ou visitar a versão original</summary>

```bash
./mvnw -Djava.awt.headless=true test
```

Os testes cobrem o terminal, os painéis Swing, convites e sessões, acesso a chamados e anexos, concorrência no atendimento e persistência após reabrir o banco. Os relatórios ficam em `target/surefire-reports/`.

Para rodar o exercício de terminal, use `./mvnw compile` e depois `java -cp target/classes SosDesk`. A opção `java -cp 'target/classes:target/dependency/*' SosDeskInterface --legado` abre a interface anterior. Os arquivos em `~/.local/share/sosdesk/historico/` e `~/.local/share/sosdesk/ultimo-chamado` pertencem ao modo legado. Foram gravados sem vínculo com uma conta de usuário e permanecem separados do banco com login.

</details>

## Onde os dados ficam

SQLite funciona localmente e o [script de migração](src/main/resources/banco/V1.sql) cria as tabelas na primeira execução. Para começar com seu próprio banco SQLite, aponte `SOSDESK_DB_PATH` para um arquivo em uma pasta protegida e use o mesmo ambiente para a aplicação e os comandos locais.

| Variável | O que controla | Padrão |
| --- | --- | --- |
| `SOSDESK_DB_PATH` | Caminho do banco SQLite, incluindo dados e anexos. | `~/.local/share/sosdesk/sosdesk.db` |
| `SOSDESK_EMAIL_DOMAIN` | Domínio aceito em novos cadastros e convites. | Opcional. Sem configuração, o sistema valida a sintaxe do e-mail. |

O [`.env.example`](.env.example) serve como referência. Exporte as variáveis no shell para que o processo Java as receba.

<details>
<summary>Inicializar o banco e criar seu primeiro atendente</summary>

Com o caminho do banco desejado configurado, execute em um terminal interativo:

```bash
java -cp 'target/classes:target/dependency/*' ComandosLocais inicializar
java -cp 'target/classes:target/dependency/*' ComandosLocais primeiro-atendente
java -cp 'target/classes:target/dependency/*' SosDeskInterface
```

O comando inicial cria o primeiro atendente somente quando o banco ainda está sem esse perfil. Digite o nome, o e-mail e a senha quando solicitado. A senha é digitada sem eco. Depois do login, use **Convidar atendente** e compartilhe o código só com o titular do e-mail. O destinatário faz o cadastro por **Tenho um convite de atendente**. Funcionários criam conta por **Cadastrar funcionário**.

</details>

<details>
<summary>Estrutura, anexos e controles de acesso</summary>

| Tabela | O que guarda |
| --- | --- |
| `users` | Contas com e-mail único, hash BCrypt, setor, perfil e situação. |
| `tickets` | Número único, problema, solicitante, prioridade, status, responsável e resolução. Solicitante, responsável e autor da resolução referenciam `users`. |
| `attachments` | Imagem, nome, chave, tipo, MIME e tamanho. Referencia o chamado e quem enviou. Há no máximo um anexo de problema e um de resolução por chamado. |
| `ticket_history` | Status anterior, novo status, horário e autor da alteração. Referencia `tickets` e `users`. |
| `agent_invites` | E-mail, hash do código, autor, validade e data de uso. |
| `login_failures` | E-mail e horário das falhas que compõem a janela de tentativas. |

Os anexos ficam como **BLOBs** no mesmo banco. A aplicação verifica extensão, conteúdo e tamanho das imagens PNG, JPG e JPEG, com limite de 5 MB e até 32.768 pixels por lado para gerar a prévia. O serviço libera a imagem somente a quem pode consultar o chamado. O backup do SQLite inclui os anexos. Proteja o banco e suas cópias com permissões do sistema operacional e teste a restauração.

As senhas usam BCrypt com custo 12, mínimo de 12 caracteres e limite de 72 bytes em UTF-8. A sessão em memória expira em oito horas ou termina ao sair ou fechar a aplicação. O banco registra falhas e limita o login a cinco falhas por endereço ou quarenta no total em dez minutos. Os convites são aleatórios, associados ao e-mail e consumidos na mesma transação que cria a conta.

</details>

> [!IMPORTANT]
> O SosDesk disponibiliza uma configuração de banco de dados demonstrativa para fins educacionais, testes e desenvolvimento local. Empresas ou desenvolvedores que desejarem replicar o projeto para utilização real deverão criar e configurar seu próprio banco de dados, integrá-lo ao SosDesk e estabelecer suas próprias credenciais, políticas de acesso, armazenamento de arquivos, backups e medidas de segurança.

A conta do sistema operacional que acessa o arquivo SQLite tem acesso direto aos dados. Para operar em várias estações, hospede os serviços e o banco sob uma conta separada, com autorização por requisição, TLS, verificação de e-mail, auditoria, backups e políticas de retenção. Para conectar outro banco relacional, será preciso adaptar o JDBC, o SQL e as migrations. Mantenha credenciais, bancos locais, anexos reais e arquivos de configuração sensíveis fora do Git.

## O que vem por aí?

| Etapa | Situação |
| --- | --- |
| Exercício Java no terminal, interface Swing, login, perfis e histórico em SQLite | **Disponível** |
| API interna para compartilhar a fila entre estações | **Próximo passo proposto** |
| Gestão de contas, transferência de chamados e recuperação operacional | **Melhorias propostas para um piloto** |

## Como este projeto começou

O SosDesk nasceu quando eu estava praticando `switch`, operador ternário e validação de entradas em Java, como estudante de Engenharia da Computação. A primeira versão era um menu com quatro opções no terminal. Ao planejar um chamado de ponta a ponta, passei a pensar também no que acontece quando a pessoa erra um campo, quando ela volta ao histórico ou quando dois atendentes tentam assumir o mesmo caso.

A implementação teve apoio de IA a partir do planejamento e das decisões registradas no projeto. O [diário de desenvolvimento](DEVLOG.md) reúne os passos, os testes e as decisões que levaram do primeiro menu à aplicação atual.
