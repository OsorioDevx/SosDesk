# SosDesk

O SosDesk é um sistema de chamados de suporte técnico para pequenas empresas, com ambiente demonstrativo local. A interface Java Swing tem login unificado, painéis de funcionário e atendente, e armazenamento SQLite. O exercício original de classificação continua disponível no terminal.

## Como funciona

1. Escolha uma das quatro categorias do menu: Hardware, Software, Internet ou Acesso e permissões.
2. Informe uma quantidade inteira de funcionários afetados, maior que zero.
3. Confira o resumo. A prioridade é **NORMAL** de 1 a 9 funcionários e **URGENTE** a partir de 10. O status inicial é **Aguardando atendimento**.

Se uma resposta for inválida, o programa explica o erro para que você possa corrigir o campo.

## Pré-requisitos

- JDK 21 ou superior. Confira a instalação com `java -version` e `javac -version`.
- Conexão com a internet para a primeira execução do Maven Wrapper, quando o Maven e as dependências ainda precisam ser baixados.

O projeto inclui o Maven Wrapper (`mvnw`), que usa a versão do Maven definida no repositório.

## Executar com banco local

Na raiz do repositório, compile com JDK 21 ou superior e abra a interface em uma sessão gráfica:

```bash
./mvnw package dependency:copy-dependencies -DincludeScope=runtime
java -cp 'target/classes:target/dependency/*' SosDeskInterface
```

Esses comandos usam a sintaxe de classpath do Linux e macOS. No Windows, use `mvnw.cmd` e separe as entradas do classpath com `;`.

Na primeira execução, a aplicação aplica o [script de criação do banco](src/main/resources/banco/V1.sql). Também é possível inicializar o banco pelo terminal:

```bash
java -cp 'target/classes:target/dependency/*' ComandosLocais inicializar
```

### Banco de dados, autenticação e configuração

| Variável de ambiente | Uso | Padrão |
| --- | --- | --- |
| `SOSDESK_DB_PATH` | Caminho para um arquivo SQLite próprio. Exporte o mesmo caminho para a interface e os comandos locais. | `~/.local/share/sosdesk/sosdesk.db` |
| `SOSDESK_EMAIL_DOMAIN` | Restringe novos cadastros e convites a um domínio corporativo, como `empresa.example`. | Campo opcional na configuração. Sem ele, endereços com sintaxe válida são aceitos. |

Use o [`.env.example`](.env.example) como referência e exporte as variáveis no shell. O Java lê o ambiente do processo. Para usar um banco próprio, configure um arquivo SQLite em uma pasta à qual apenas a conta do sistema operacional responsável pela aplicação tenha acesso. A integração com outro banco relacional exige adaptar o JDBC, o SQL e as migrations.

O Swing chama serviços Java no mesmo processo. `AutenticacaoSosDesk` valida credenciais e sessões. `ChamadosSosDesk` confere perfil, autoria e responsabilidade em cada operação, inclusive em chamadas diretas ao serviço. `BancoSosDesk` usa o driver SQLite JDBC, consultas parametrizadas, transações e chaves estrangeiras. O painel consulta a sessão para descobrir o perfil, e o botão **Sair** encerra a sessão em memória. Sessões vencem após oito horas ou quando a aplicação fecha.

As senhas usam BCrypt com custo 12, mínimo de 12 caracteres e limite de 72 bytes em UTF-8. O banco registra falhas de login e aplica uma janela de dez minutos, com até cinco falhas por endereço ou quarenta no total. O convite de atendente é aleatório, vinculado ao e-mail, válido por 24 horas e consumido uma única vez em transação. O banco guarda o hash do convite.

| Tabela | Dados e relações |
| --- | --- |
| `users` | Nome, e-mail único, hash da senha, setor, perfil, situação da conta e data de criação. |
| `tickets` | Número único, solicitante, categoria, descrição, quantidade, prioridade, estado, atendente e resolução. Solicitante, responsável e autor da resolução referenciam `users`. |
| `attachments` | Imagem, nome original, chave, MIME, tamanho, tipo e data. Referencia o chamado e o usuário que enviou o arquivo. Há no máximo um anexo por tipo em cada chamado. |
| `ticket_history` | Estado anterior, novo estado, autor e data de cada transição. Referencia `tickets` e `users`. |
| `agent_invites` | E-mail, hash do código, atendente que gerou o convite, validade e data de uso. |
| `login_failures` | Endereço e horário de cada falha usada na limitação de tentativas. |

O SQLite armazena as imagens como BLOBs, junto com seus metadados. Assim, a criação ou conclusão do chamado, o anexo e o histórico são gravados na mesma transação. A aplicação aceita PNG, JPG e JPEG de até 5 MB, verifica o conteúdo e só disponibiliza a imagem a quem pode consultar o chamado. O caminho do banco também define onde ficam os anexos. Faça os backups com as ferramentas do SQLite e proteja o arquivo e suas cópias com as permissões do sistema operacional.

### Perfis e fluxo de atendimento

- **Funcionário** se cadastra pelo formulário público com nome, e-mail, setor e senha. Pode abrir chamados e consultar apenas os próprios registros, incluindo anexos, histórico e resolução. O setor vem do cadastro.
- **Atendente** usa a mesma tela de login. Consulta os chamados da empresa, pesquisa por número ou solicitante e filtra por estado, categoria, prioridade, setor, funcionário ou data. Pode gerar convites, assumir chamados e concluir os que estiverem sob sua responsabilidade.

O chamado nasce **Aguardando atendimento**. Ao assumir, passa a **Em atendimento**. A atualização condicional dentro da transação permite que apenas um atendente assuma cada chamado. Para passar a **Resolvido**, o responsável descreve a solução, pode anexar uma evidência e confirma a conclusão. O histórico exibe quem alterou o estado e quando. A duração é calculada entre os horários de abertura e conclusão.

### Criar o primeiro atendente

Em um terminal interativo, com acesso local ao banco, execute:

```bash
java -cp 'target/classes:target/dependency/*' ComandosLocais primeiro-atendente
```

Informe nome, e-mail e senha quando solicitado. A senha é digitada sem eco e fica fora dos argumentos do processo. O comando funciona somente se o banco ainda estiver sem atendentes. Depois, entre com essa conta e use **Convidar atendente** para gerar um código. Envie o código somente ao titular do e-mail e peça que use **Tenho um convite de atendente** na tela de login.

### Popular e testar os dois perfis

Use um arquivo separado e vazio para o ambiente de demonstração:

```bash
export SOSDESK_DB_PATH="$PWD/dados-locais/demo.sqlite3"
export SOSDESK_EMAIL_DOMAIN=empresa.example
java -cp 'target/classes:target/dependency/*' ComandosLocais demo
java -cp 'target/classes:target/dependency/*' SosDeskInterface
```

O comando cria três funcionários fictícios de setores diferentes, dois atendentes e chamados em todos os estados, com as duas prioridades. As senhas aleatórias são exibidas no terminal durante a criação. Guarde-as apenas para uso local. O comando recusa um banco que já tenha usuários.

1. Entre como `ana.rh@empresa.example`. Abra um chamado de Internet com `10` afetados e confira que ele aparece como **URGENTE** em **Meus chamados**.
2. Saia e entre como `luna.suporte@empresa.example`. Busque pelo número, assuma o chamado e conclua com uma descrição e, se quiser, uma imagem.
3. Entre novamente como Ana e confira a solução, o histórico e o tempo decorrido. Entre como outro funcionário para conferir a lista de chamados desse perfil.

> O SosDesk disponibiliza uma configuração de banco de dados demonstrativa para fins educacionais, testes e desenvolvimento local. Empresas ou desenvolvedores que desejarem replicar o projeto para utilização real deverão criar e configurar seu próprio banco de dados, integrá-lo ao SosDesk e estabelecer suas próprias credenciais, políticas de acesso, armazenamento de arquivos, backups e medidas de segurança.

O ambiente demonstrativo roda em um único computador com uma fronteira de acesso definida pelo sistema operacional. A conta que consegue ler ou modificar o arquivo do banco tem acesso direto aos dados. Para uso empresarial com estações diferentes, coloque as operações e o banco em um serviço sob uma conta separada, com autenticação, autorização por requisição, TLS, auditoria, backups e políticas de retenção. O cadastro local valida a sintaxe e pode restringir o domínio, mas a verificação de que o e-mail pertence ao solicitante depende de uma integração corporativa.

### Consultar os dados da versão anterior

O comando `java -cp 'target/classes:target/dependency/*' SosDeskInterface --legado` abre a interface local anterior, com os arquivos em `~/.local/share/sosdesk/historico/` e `~/.local/share/sosdesk/ultimo-chamado`. Esse modo continua separado do banco e das contas. Os registros anteriores à autenticação não têm um identificador confiável de solicitante para serem associados automaticamente a uma conta.

A versão gráfica salva cada novo chamado em `~/.local/share/sosdesk/historico/`, com uma cópia do anexo. O último chamado gravado pela versão anterior também aparece na lista, a partir do arquivo `~/.local/share/sosdesk/ultimo-chamado`. O histórico fica disponível ao reabrir a janela.

## Executar no terminal

Na raiz do repositório, compile e inicie o programa:

```bash
./mvnw compile
java -cp target/classes SosDesk
```

Digite uma resposta por linha e pressione Enter. Exemplo de uma execução:

```text
================================
       SOSDESK SYSTEM
================================

Selecione a categoria do problema:

1 - Hardware
2 - Software
3 - Internet
4 - Acesso e permissões

Digite sua opção: 3

Quantos funcionários foram afetados? 10

================================
       CHAMADO REGISTRADO
================================

Categoria: Internet
Funcionários afetados: 10
Prioridade: URGENTE
Status: Aguardando atendimento
```

## Rodar os testes

Na raiz do repositório, execute:

```bash
./mvnw test
```

Os testes JUnit cobrem o fluxo original, cadastro e autenticação, convites, autorização de chamados e anexos, persistência após reabrir o banco e concorrência no atendimento. Para simular os painéis Swing sem abrir janelas, use `./mvnw -Djava.awt.headless=true test`. O Maven grava os relatórios em `target/surefire-reports/`.

## Código e conceitos praticados

- [SosDesk.java](src/main/java/SosDesk.java) usa `Scanner` para ler a entrada, `switch` com `case`, `break` e `default` para selecionar a categoria e um ternário para definir a prioridade. A validação acontece antes do cálculo e da exibição do resumo.
- [SosDeskInterface.java](src/main/java/SosDeskInterface.java) implementa o formulário e o resumo com Java Swing. As duas interfaces usam as mesmas [regras do chamado](src/main/java/RegrasDoChamado.java).
- [SosDeskTest.java](src/test/java/SosDeskTest.java) usa JUnit 5 para exercitar o fluxo do terminal com diferentes entradas.
- [pom.xml](pom.xml) define a compilação para Java 21 e as dependências de teste.
