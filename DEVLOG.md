# Diário de desenvolvimento do SosDesk

Registro das decisões, dificuldades e verificações realizadas em 16 de dezembro de 2026. O SosDesk começou como um exercício de Java no terminal para praticar `switch`, operador ternário e validação de entradas.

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

Os chamados válidos exibiram o status **Aguardando atendimento**. Testar `9` e `10` verificou os dois lados da fronteira da prioridade. A suíte automatizada passou com **24 testes, zero falhas, zero erros e zero ignorados** na verificação da etapa e novamente na preparação deste diário.

## 8. Preparação para o GitHub

O [README](README.md) documenta o objetivo do projeto, os requisitos, um exemplo de execução e os comandos para iniciar o aplicativo e rodar os testes. O `.gitignore`, incluído na configuração do Maven, exclui os artefatos de compilação e as configurações locais do IntelliJ. Commits `2a03f64` e `f2ecf49`.

## Extensão com interface gráfica

O projeto ganhou uma janela em Java Swing com formulário e resumo do último chamado. As categorias, a validação da quantidade, a classificação de prioridade e o status inicial foram compartilhados entre a janela e o terminal. A verificação em modo *headless* acionou os componentes Swing sem abrir uma janela. Foram conferidas a seleção obrigatória de categoria, entradas inválidas, as quatro categorias, a fronteira entre `9` e `10` e a preservação do último chamado após uma nova entrada inválida. A suíte do terminal continuou com 24 testes aprovados. Commit `98b8f16`.
