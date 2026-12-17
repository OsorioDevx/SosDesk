# SosDesk

O SosDesk é um sistema de chamados de suporte técnico para uma empresa fictícia. Pela interface gráfica ou pelo terminal, você escolhe a categoria do problema, informa quantos funcionários foram afetados e recebe um resumo com a prioridade e o status inicial do chamado.

## Como funciona

1. Escolha uma das quatro categorias do menu: Hardware, Software, Internet ou Acesso e permissões.
2. Informe uma quantidade inteira de funcionários afetados, maior que zero.
3. Confira o resumo. A prioridade é **NORMAL** de 1 a 9 funcionários e **URGENTE** a partir de 10. O status inicial é **Aguardando atendimento**.

Se uma resposta for inválida, o programa explica o erro para que você possa corrigir o campo.

## Pré-requisitos

- JDK 21 ou superior. Confira a instalação com `java -version` e `javac -version`.
- Conexão com a internet para a primeira execução do Maven Wrapper, quando o Maven e as dependências ainda precisam ser baixados.

O projeto inclui o Maven Wrapper (`mvnw`), que usa a versão do Maven definida no repositório.

## Abrir a interface gráfica

Na raiz do repositório, execute os comandos abaixo em uma sessão com ambiente gráfico:

```bash
./mvnw compile
java -cp target/classes SosDeskInterface
```

Escolha a categoria, informe a quantidade e descreva o problema em até 500 caracteres. Se quiser, informe seu setor (RH, Financeiro, Administrativo, Marketing, Diretoria ou Comercial). Você pode selecionar ou arrastar uma imagem PNG, JPG ou JPEG de até 5 MB para a área de anexo. Confira a prévia e, se precisar, remova ou substitua a imagem antes de clicar em **Registrar chamado**.

A validação confere o conteúdo da imagem e limita as dimensões a 32.768 pixels por lado para gerar a prévia.

No painel **Histórico de chamados**, selecione um registro para consultar a categoria, o setor, a quantidade, a prioridade, o status, a descrição e a prévia do anexo. A lista começa pelo chamado mais recente.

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

Os testes JUnit cobrem as interações do terminal, a fronteira de prioridade entre `9` e `10`, a validação de descrições e anexos e a recuperação do último chamado salvo. O Maven exibe o resultado no terminal e grava os relatórios em `target/surefire-reports/`.

## Código e conceitos praticados

- [SosDesk.java](src/main/java/SosDesk.java) usa `Scanner` para ler a entrada, `switch` com `case`, `break` e `default` para selecionar a categoria e um ternário para definir a prioridade. A validação acontece antes do cálculo e da exibição do resumo.
- [SosDeskInterface.java](src/main/java/SosDeskInterface.java) implementa o formulário e o resumo com Java Swing. As duas interfaces usam as mesmas [regras do chamado](src/main/java/RegrasDoChamado.java).
- [SosDeskTest.java](src/test/java/SosDeskTest.java) usa JUnit 5 para exercitar o fluxo do terminal com diferentes entradas.
- [pom.xml](pom.xml) define a compilação para Java 21 e as dependências de teste.
