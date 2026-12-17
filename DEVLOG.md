# Diário de desenvolvimento do SosDesk

Registro das decisões, dificuldades e verificações realizadas em 16 e 17 de dezembro de 2026. O SosDesk começou como um exercício de Java no terminal para praticar `switch`, operador ternário e validação de entradas.

## 1. Planejamento

O fluxo foi dividido em três partes. A entrada recebe a categoria e a quantidade de funcionários afetados. O processamento valida os dois dados e define a prioridade. A saída mostra o resumo com o status inicial **Aguardando atendimento**.

Na simulação guiada, a sequência `8 → 3 → 0 → 10` ajudou a definir o que acontece após cada resposta. A opção `8` deve repetir a pergunta da categoria. A opção `3` seleciona Internet. O `0` deve repetir apenas a pergunta da quantidade. A última resposta, `10`, permite registrar um chamado urgente. A simulação também revelou uma lacuna na formulação inicial «mais de 10». A regra foi explicitada como **10 ou mais**.

O repositório `OsorioDevx/SosDesk` foi criado como privado e vinculado à branch `main`. As mensagens de commit seguiram a convenção do iuricode, com emoji, tipo e descrição.

## 2. Estrutura inicial

A pasta já tinha configurações do IntelliJ. O terminal reconheceu `java`. O compilador `javac` foi localizado pela inspeção dos JDKs instalados e executado pelo caminho completo. Após o planejamento guiado, a implementação passou ao assistente com autorização do usuário. A primeira versão usou `Scanner` para ler a opção e imprimir o número recebido. As entradas `3` e `8` confirmaram a leitura de inteiros. Texto, decimal e fim da entrada exibiram uma mensagem de erro. Commit `17bc27f`.

Uma alteração na configuração do módulo fez o IntelliJ exibir a pasta pai `projects` e os projetos vizinhos. A raiz foi corrigida para apontar para `SosDesk` e `src` foi marcada como pasta de código-fonte. Com a adoção do Maven, o código passou para `src/main/java` e os testes para `src/test/java`.

## 3. Seleção da categoria

O `switch` tradicional associou as quatro opções a Hardware, Software, Internet e Acesso e permissões. O `break` encerra o `switch` após a atribuição da categoria. O `default` sinaliza um inteiro fora das opções disponíveis. Os testes dessa etapa confirmaram as quatro associações e a rejeição de `5`, `8` e `-1`. Commit `c6bd99e`.

## 4. Prioridade e resumo

O ternário escolhe entre `URGENTE` e `NORMAL` a partir da quantidade validada. Os `if` tratam as situações em que o fluxo precisa mudar, como uma quantidade inválida. O resumo passou a exibir categoria, quantidade, prioridade e status. Os valores `1` e `9` produziram `NORMAL`, enquanto `10` e `15` produziram `URGENTE`. Commit `94c6c22`.

## 5. Programação preventiva

O programa passou a ler uma linha inteira por tentativa e a convertê-la com `Integer.parseInt()`. Quando a conversão falha, o `catch` apresenta o erro e o laço repete a pergunta. A leitura por linha permite rejeitar `1 2` como uma resposta única. A validação de quantidade preserva a categoria já escolhida, e o fim da entrada encerra o programa sem registrar um chamado incompleto. As 12 execuções dessa etapa passaram, incluindo a sequência planejada `8 → 3 → 0 → 10`. Commit `4189752`.

## 6. Organização e refatoração

Antes da refatoração, o projeto adotou o Maven Wrapper, a compilação para Java 21 e o JUnit 5. Com o Wrapper, `./mvnw test` usa a versão do Maven definida no projeto. A suíte chama o mesmo `main` que o usuário executa no terminal e verifica as saídas com entradas simuladas. Commits `f2ecf49` e `c29e550`.

A refatoração extraiu a exibição do menu, do cabeçalho e do resumo para métodos próprios. Os nomes das categorias e o limiar de urgência ganharam constantes. A comparação antes e depois da mudança mostrou saída e código de retorno idênticos em 12 cenários, e os 24 testes JUnit passaram. Commit `8427195`.

## 7. Resultados dos testes

| Cenário conferido no terminal | Resultado observado |
| --- | --- |
| Categoria `1`, quantidade `1` | Hardware, `NORMAL` |
| Categoria `2`, quantidade `9` | Software, `NORMAL` |
| Categoria `3`, quantidade `10` | Internet, `URGENTE` |
| Categoria `4`, quantidade `15` | Acesso e permissões, `URGENTE` |
| Categoria `5` ou `8` | Mensagem de erro e nova pergunta de categoria |
| Quantidade `0` ou `-5` | Mensagem de erro e nova pergunta de quantidade, com a categoria preservada |
| Texto, decimal, linha vazia, dois números na mesma linha ou valor fora do intervalo de `int` | Mensagem de erro e repetição da pergunta correspondente |
| Fim da entrada durante o preenchimento | Encerramento sem registro |

Os chamados válidos exibiram o status **Aguardando atendimento**. Testar `9` e `10` verificou os dois lados da fronteira da prioridade. A suíte automatizada passou com **24 testes, zero falhas, zero erros e zero ignorados** na verificação da etapa e novamente na preparação da primeira versão deste diário.

## 8. Preparação para o GitHub

O [README](README.md) documenta o objetivo do projeto, os requisitos, um exemplo de execução e os comandos para iniciar o aplicativo e rodar os testes. O `.gitignore`, incluído na configuração do Maven, exclui os artefatos de compilação e as configurações locais do IntelliJ. Commits `2a03f64` e `f2ecf49`.

## Extensão com interface gráfica

O projeto ganhou uma janela em Java Swing com formulário e resumo do último chamado. As categorias, a validação da quantidade, a classificação de prioridade e o status inicial foram compartilhados entre a janela e o terminal. A verificação em modo *headless* acionou os componentes Swing sem abrir uma janela. Foram conferidas a seleção obrigatória de categoria, entradas inválidas, as quatro categorias, a fronteira entre `9` e `10` e a preservação do último chamado após uma nova entrada inválida. A suíte do terminal continuou com 24 testes aprovados. Commit `98b8f16`.

## Descrição do problema e anexo de imagem

A descrição tornou-se obrigatória no formulário Swing. O campo aceita várias linhas e conta até 500 caracteres Unicode. A interface bloqueia a digitação ou colagem acima do limite, e o registro rejeita descrições vazias ou formadas apenas por espaços. O resumo recupera o texto com as quebras de linha originais.

O anexo ficou opcional. A imagem pode ser selecionada ou arrastada para o formulário, com prévia e opções para remover ou substituir. A validação confere a extensão, o conteúdo da imagem e o limite de 5 MB. A leitura ocorre fora da rotina principal da interface, e uma tentativa de substituição inválida mantém o anexo anterior disponível.

A janela passou a salvar apenas o último chamado em um arquivo local com a descrição e uma cópia da imagem. Isso permite reabrir o resumo com a prévia mesmo quando o arquivo de origem foi removido. A suíte passou de **24 para 35 testes aprovados**. Os novos casos cobriram descrições em branco, o limite de caracteres, os três formatos aceitos, imagens inválidas ou grandes demais, substituição, remoção e recuperação do registro salvo. Commit `7b283bc`.

## Campo de setor

O formulário ganhou uma lista opcional com RH, Financeiro, Administrativo, Marketing, Diretoria e Comercial. O valor selecionado é salvo com o chamado e reaparece no resumo ao reabrir a janela. O setor ficou no fim do formato de gravação para que arquivos anteriores continuem sendo lidos. O resumo exibe **Não informado** quando o usuário deixa o campo em branco ou abre um chamado salvo antes dessa mudança.

Os testes conferiram as seis opções da lista, a exibição e a recuperação do setor selecionado, o registro sem setor e a leitura de um arquivo anterior com anexo. A suíte passou para **37 testes aprovados**. Na revisão do campo de setor, o Maven executou novamente os 24 casos do terminal, os 11 casos de validação e persistência e os 2 casos da interface Swing em modo *headless*. Todos passaram, com zero falhas, zero erros e zero ignorados. Commit `1d9d78b`.

## Histórico de chamados

A interface Swing ganhou uma lista com a data e a categoria de cada chamado, do mais recente ao mais antigo. Selecionar uma linha carrega a descrição, o setor e a prévia do anexo no painel de detalhes. A listagem lê apenas a categoria e a data de cada registro. O conteúdo completo e a imagem são carregados quando o chamado é selecionado.

O histórico reutiliza o formato de gravação existente. Cada novo chamado é salvo em um arquivo `.chamado` próprio em `~/.local/share/sosdesk/historico/`, com uma cópia do anexo. O arquivo `ultimo-chamado` da versão anterior é incluído na lista como o registro mais antigo disponível. Naquela versão, sucessivos registros sobrescreviam o mesmo arquivo, então só o último chamado gravado antes da atualização pode ser consultado.

Os testes confirmaram a ordem dos registros após reabrir a aplicação, a leitura do chamado da versão anterior e a consulta dos demais chamados quando um arquivo está corrompido. O teste da interface em modo *headless* alternou entre dois registros e conferiu a descrição, o setor e o anexo de cada um, inclusive após excluir a imagem original de um deles. Na atualização deste diário, os **39 testes JUnit passaram**, com zero falhas, zero erros e zero ignorados. Commit da implementação `75236e0`.

## Redesign da interface Swing

O redesign foi desenvolvido na branch `redesign`. A primeira versão partiu da paleta descrita no pedido. Quando a imagem de referência chegou, a tela de cadastro ganhou um cabeçalho com a marca SosDesk em destaque, um headset violeta preenchido e um gradiente entre violeta e azul em “Desk”. A interface manteve o fundo azul-marinho, com iluminação suave nos cabeçalhos e ícones maiores nos cartões de categoria.

O menu lateral separa **Novo chamado** de **Histórico**. Os cartões passaram a servir como controles de seleção da categoria. Ao registrar um chamado, a janela abre o histórico com o novo registro selecionado e uma confirmação. Se o usuário volta ao formulário, os valores preenchidos continuam disponíveis. O histórico mantém o setor, a descrição, a prévia do anexo e os indicadores de prioridade e status.

As cores, fontes, espaçamentos e estilos reutilizáveis foram centralizados em [TemaSosDesk.java](src/main/java/TemaSosDesk.java), e os ícones em [IconeSosDesk.java](src/main/java/IconeSosDesk.java). A implementação usou Java Swing e Java 2D. As regras de negócio e o formato de armazenamento foram preservados. Commit da implementação `9f78472`.

Na primeira verificação visual em modo *headless*, a janela estreita comprimia os cartões ao mudar de quatro para duas colunas. O cálculo do layout foi ajustado para refazer a grade antes de distribuir o espaço. O teste de redimensionamento verificou a mudança de `1120` para `744` pixels, a altura dos cartões e a preservação da categoria selecionada.

O Maven executou **40 testes JUnit**, com zero falhas, zero erros e zero ignorados. A suíte verificou o terminal, a validação e a persistência dos chamados, o histórico e a interface Swing, incluindo navegação, anexos e redimensionamento. As telas de cadastro e histórico também foram conferidas em imagens renderizadas a partir dos componentes Swing.

## Autenticação, perfis e banco de dados

A branch `autenticacao` reaproveitou o tema Swing, o formulário de abertura e as validações de imagem. O login passou a usar uma única tela. Após validar as credenciais, a aplicação consulta o perfil salvo e abre o painel correspondente. O cadastro de funcionário atribui `FUNCIONARIO` automaticamente, e o e-mail é normalizado antes da verificação de duplicidade. As senhas são armazenadas com BCrypt de custo 12. A sessão em memória expira após oito horas ou é encerrada ao sair, e as falhas de login são registradas no banco para limitar novas tentativas.

O primeiro `ATENDENTE` é criado por um comando local, com a senha digitada sem eco no terminal. Os demais entram por convite individual, vinculado ao e-mail, válido por 24 horas e de uso único. O banco guarda o hash do convite e registra seu consumo na mesma transação que cria a conta.

O funcionário acompanha apenas os próprios chamados. O atendente consulta e filtra a fila da empresa e pode assumir chamados aguardando atendimento. A atribuição usa uma atualização condicional em transação, para que dois atendentes não assumam o mesmo registro. Somente o responsável pode concluir o chamado, preenchendo a solução e, se quiser, anexando uma evidência. Os serviços verificam a sessão, o perfil e a relação do usuário com o chamado antes de liberar os dados ou os anexos.

O SQLite foi escolhido para execução local com Java e Maven. A [migração inicial](src/main/resources/banco/V1.sql) cria as tabelas de usuários, chamados, anexos, histórico, convites e falhas de login. As imagens são gravadas como BLOBs, de modo que a abertura ou a conclusão do chamado, o anexo e a alteração de status possam ser confirmados na mesma transação. Os registros salvos antes da autenticação continuam acessíveis pelo modo legado, pois foram criados sem vínculo com uma conta de usuário. Commit da implementação `89507a2`.

Durante os testes, a leitura do atendente responsável falhou quando o campo estava vazio. O driver SQLite devolvia um erro na conversão direta para `Long`. A leitura passou a usar `getLong()` seguido de `wasNull()` para distinguir um chamado que ainda aguarda responsável.

A suíte chegou a **50 testes JUnit aprovados**, com zero falhas, zero erros e zero ignorados. Os 10 novos casos cobriram cadastro, duplicidade, convites, login, encerramento e expiração de sessão, acesso direto por ID, abertura, filtros, resolução com e sem evidência, persistência e disputa pelo mesmo chamado. Os painéis dos dois perfis foram conferidos em Swing no modo *headless*. Em bancos temporários, também foram verificados o cadastro inicial sem eco da senha, a recusa de um segundo cadastro por esse comando e a carga de três funcionários, dois atendentes e chamados nos três estados.

## Redesign do README

Em 17 de dezembro de 2026, o [README](README.md) passou a abrir com “Menos burocracia. Mais soluções.” e um exemplo de pedido de suporte. Uma tabela mostra o que o funcionário e o atendente conseguem fazer, e um diagrama Mermaid acompanha o chamado da abertura à consulta da solução. Os blocos expansíveis mantêm os comandos por sistema operacional, os detalhes do banco e os controles de acesso disponíveis para quem precisar deles.

O [banner](docs/assets/banner.svg) reaproveita o azul-marinho, os gradientes violetas e o headset da marca. A [faixa de tecnologias](docs/assets/tecnologias.svg) destaca Java, Swing e SQLite. Os dois SVGs ficaram em `docs/assets`, com cores próprias para manter a leitura nos temas claro e escuro e textos alternativos no README.

As duas capturas foram geradas a partir dos componentes reais do Java Swing, com dados fictícios em um banco SQLite temporário. A [tela do funcionário](docs/assets/funcionario.png) mostra a abertura de um chamado de Internet, com setor RH e 10 pessoas afetadas. A [tela do atendente](docs/assets/atendente.png) mostra os filtros da fila, três chamados fictícios e a seleção de um chamado urgente.

Na validação local, foram conferidos os links, as âncoras, os textos alternativos e os caminhos das imagens. Os SVGs foram renderizados, as duas capturas foram inspecionadas e o Mermaid 11.12.0 aceitou o diagrama com cinco nós e quatro conexões. O comando `./mvnw package dependency:copy-dependencies -DincludeScope=runtime` concluiu a compilação, copiou as dependências de execução e passou nos **50 testes JUnit**. O comando de carga da demonstração também foi conferido em um banco temporário.

A alteração ficou restrita à documentação e aos recursos visuais. O commit `7969225` entrou na `main` pelo [PR #3](https://github.com/OsorioDevx/SosDesk/pull/3).
