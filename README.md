# Checkout de loja virtual com Padrões de Projeto em Java

Projeto do desafio **"Explorando Padrões de Projeto na Prática com Java"** da [DIO](https://www.dio.me).

O sistema simula o checkout de uma loja virtual: monta o pedido, calcula o frete, cobra o cliente por um serviço de pagamento externo, salva o pedido, dá baixa no estoque e avisa o cliente por e-mail. Cada uma dessas etapas usa um padrão de projeto escolhido para resolver um problema concreto do fluxo.

Foi feito em **Java puro (17+)**, sem frameworks, para que os padrões apareçam no código de forma explícita. No fim do README há uma seção mostrando como cada um deles aparece no **Spring Framework**.

## Padrões utilizados

| Padrão | Categoria (GoF) | Onde está | Por que foi usado |
|---|---|---|---|
| **Singleton** | Criacional | `config/ConfiguracaoLoja` | As regras da loja (estado de origem, valor do frete grátis) precisam ser únicas para o sistema inteiro. |
| **Builder** | Criacional | `dominio/Pedido.Builder` | O pedido tem várias partes, algumas opcionais, e regras que dependem da combinação delas. |
| **Strategy** | Comportamental | `frete/CalculadoraFrete` e implementações | Cada tipo de envio tem uma regra de frete diferente, escolhida em tempo de execução. |
| **Template Method** | Comportamental | `frete/FreteCalculadoPorPeso` | Econômico e Expresso seguem o mesmo roteiro de cálculo; só os valores mudam. |
| **Adapter** | Estrutural | `pagamento/PagFacilAdapter` | O SDK de pagamento de terceiros tem uma interface incompatível com a do sistema. |
| **Observer** | Comportamental | `eventos/PublicadorDeEventos` e observadores | Várias ações precisam acontecer após a compra sem que o checkout conheça cada uma. |
| **Facade** | Estrutural | `fachada/CheckoutFacade` | Finalizar a compra envolve vários subsistemas; quem usa precisa chamar um método só. |

Extra: o projeto também usa **Repository** (`repositorio/PedidoRepository`), que não é do catálogo GoF, mas separa a regra de negócio de onde os pedidos ficam guardados.

## Como o fluxo funciona

```mermaid
flowchart LR
    A[Pedido.Builder] -->|build| B[CheckoutFacade.finalizarCompra]
    B --> C{Estoque OK?}
    C -- não --> X[EstoqueInsuficienteException<br/>nada é cobrado]
    C -- sim --> D[CalculadoraFrete<br/>Strategy]
    D --> E[GatewayPagamento<br/>PagFacilAdapter]
    E -- recusado --> R[status PAGAMENTO_RECUSADO<br/>evento publicado]
    E -- aprovado --> F[PedidoRepository.salvar]
    F --> G[PublicadorDeEventos<br/>Observer]
    G --> H[NotificacaoPorEmail]
    G --> I[BaixaDeEstoque]
    G --> J[LogDeAuditoria]
```

## Os padrões em detalhe

### 1. Singleton: `ConfiguracaoLoja`

**Problema:** o estado de onde saem os envios e o valor mínimo do frete grátis são usados em vários lugares. Se cada classe criasse a sua própria configuração, nada garantiria que todas usam os mesmos valores.

**Solução:** construtor privado e uma única instância acessada por `getInstancia()`. Foi usado o idioma *Initialization-on-demand holder*, que cria a instância só no primeiro uso e é thread-safe sem `synchronized`:

```java
private static final class Holder {
    private static final ConfiguracaoLoja INSTANCIA = new ConfiguracaoLoja();
}

public static ConfiguracaoLoja getInstancia() {
    return Holder.INSTANCIA;
}
```

A classe é imutável, o que evita o maior risco de um Singleton: estado global sendo alterado por qualquer parte do código.

### 2. Builder: `Pedido.Builder`

**Problema:** um pedido precisa de cliente, itens, tipo de envio e, às vezes, endereço. Com um construtor comum seriam muitos parâmetros e seria possível criar um pedido inválido (por exemplo, entrega sem endereço).

**Solução:** o pedido é montado passo a passo e só é criado depois de `build()` validar tudo. O Builder também junta itens repetidos:

```java
Pedido pedido = Pedido.builder()
        .cliente(ana)
        .entregarEm(enderecoNoRio)
        .tipoEnvio(TipoEnvio.ECONOMICO)
        .item(fone, 1)
        .item(mousepad, 1)
        .build();
```

### 3. Strategy: `CalculadoraFrete`

**Problema:** cada forma de envio calcula o frete de um jeito. Colocar tudo num método com `if/else` ou `switch` faria esse método crescer a cada novo tipo de envio.

**Solução:** uma interface com uma implementação por regra (`FreteEconomico`, `FreteExpresso`, `RetiradaNaLoja`). O `CheckoutFacade` recebe a lista de estratégias e escolhe a certa pelo tipo de envio do pedido. Para criar um novo frete, basta uma nova classe; o checkout não muda (princípio aberto/fechado).

```java
public interface CalculadoraFrete {
    TipoEnvio tipo();
    CotacaoFrete cotar(Pedido pedido);
}
```

### 4. Template Method: `FreteCalculadoPorPeso`

**Problema:** Econômico e Expresso seguem o mesmo roteiro (ver se o destino é em outro estado, checar frete grátis, somar taxa base + valor por kg + adicional interestadual). Escrever isso duas vezes geraria código duplicado.

**Solução:** o roteiro fica no método `final cotar()` da classe abstrata, e as subclasses só informam os valores (`taxaBase()`, `valorPorKg()`, `prazoDiasUteis()`...). O Expresso usa o gancho `ofereceFreteGratis()` para desligar o frete grátis. Aqui o Template Method trabalha junto com o Strategy: cada subclasse continua sendo uma estratégia.

### 5. Adapter: `PagFacilAdapter`

**Problema:** o pagamento é feito por um SDK de terceiros (simulado em `PagFacilSdk`) que trabalha com valores em centavos, nomes em inglês e respostas em `Map`. Não dá para alterar o SDK, e espalhar esses detalhes pelo sistema deixaria tudo preso a esse fornecedor.

**Solução:** o sistema conversa apenas com a interface `GatewayPagamento`. O adaptador implementa essa interface e traduz a chamada nos dois sentidos:

```java
long centavos = emCentavos(valor);                       // R$ 148,00 -> 14800
Map<String, String> resposta = sdk.createCharge(cliente.email(), centavos, codigoNaPagFacil(metodo));
if ("PAID".equals(resposta.get("status"))) {
    return ResultadoPagamento.aprovado(resposta.get("id"));
}
```

Se a loja trocar de empresa de pagamento, basta escrever outro adaptador.

### 6. Observer: `PublicadorDeEventos`

**Problema:** depois da compra é preciso mandar e-mail, dar baixa no estoque e registrar auditoria. Se o checkout chamasse cada ação diretamente, ficaria acoplado a todas e teria de ser alterado sempre que surgisse uma nova (por exemplo, aviso por WhatsApp).

**Solução:** o checkout só publica um `EventoPedido`. Os observadores (`NotificacaoPorEmail`, `BaixaDeEstoque`, `LogDeAuditoria`) se inscrevem no publicador e reagem sozinhos. Uma nova ação é só um novo `PedidoObserver` inscrito.

### 7. Facade: `CheckoutFacade`

**Problema:** finalizar a compra envolve estoque, frete, pagamento, repositório e eventos, numa ordem que importa (por exemplo, conferir o estoque **antes** de cobrar).

**Solução:** um único método, `finalizarCompra(pedido, metodo)`, esconde todo o fluxo e devolve um `Recibo`. Quem usa o checkout (uma tela, uma API, um teste) não precisa saber como cada parte funciona. As dependências chegam pelo construtor, o que facilita trocar implementações e testar.

## Como executar

Requisitos: **Java 17 ou superior** e **Maven 3.8+**.

```bash
# rodar os testes
mvn test

# gerar o .jar e executar a demonstração
mvn package
java -jar target/checkout-padroes-de-projeto-java-1.0.0.jar
```

Também é possível abrir o projeto no IntelliJ, Eclipse ou VS Code e executar a classe `br.com.dio.checkout.Main`.

### Saída da demonstração

A `Main` monta as dependências e executa seis cenários: comparação de fretes, três compras aprovadas, um pagamento recusado e uma compra sem estoque. (Os números dos pedidos mudam a cada execução.)

```text
== DIO Store | envios a partir de SP | frete econômico grátis acima de R$ 199,90

== 1) Cotação de frete para o mesmo carrinho (1 Mousepad XL, entrega em Salvador/BA)
  Econômico          R$ 25,80   8 dias úteis
  Expresso           R$ 41,60   3 dias úteis
  Retirada na loja   R$ 0,00    1 dia útil

== 2) Compra com frete grátis (econômico para o RJ, Pix)
  [E-MAIL para ana@email.com] Oi, Ana! Seu pedido PED-1E3FE6CC na DIO Store foi confirmado e já está sendo separado.
  Pedido PED-1E3FE6CC (PAGO)
    Subtotal ......... R$ 249,80
    Frete ............ GRÁTIS (Econômico, 8 dias úteis)
    Total ............ R$ 249,80
    Pagamento ........ Pix, transação pf_000001

== 3) Compra com frete expresso dentro de SP (cartão)
  [E-MAIL para bruno@email.com] Oi, Bruno! Seu pedido PED-7BC0BEF0 na DIO Store foi confirmado e já está sendo separado.
  Pedido PED-7BC0BEF0 (PAGO)
    Subtotal ......... R$ 119,80
    Frete ............ R$ 28,20 (Expresso, 1 dia útil)
    Total ............ R$ 148,00
    Pagamento ........ Cartão de crédito, transação pf_000002

== 4) Retirada na loja (boleto)
  ...

== 5) Pagamento recusado pela operadora (acima do limite)
  [E-MAIL para diego@email.com] Oi, Diego. O pagamento do pedido PED-AAEFC86E não foi aprovado. Tente outra forma de pagamento.
  [não finalizado] Pagamento do pedido PED-AAEFC86E recusado: Valor acima do limite aceito pela operadora

== 6) Estoque insuficiente (nada é cobrado)
  [não finalizado] Estoque insuficiente para o produto CADEIRA-ERGO: pedido 3, disponível 2

== Estoque depois das compras
  Fone Bluetooth         9 un.
  Teclado mecânico       4 un.
  Mousepad XL            17 un.
  Monitor 27 polegadas   3 un.
  Cadeira ergonômica     2 un.
```

## Testes

São 30 testes com JUnit 5, um arquivo por padrão:

| Arquivo | O que verifica |
|---|---|
| `ConfiguracaoLojaTest` | mesma instância sempre, inclusive com várias threads |
| `PedidoBuilderTest` | montagem, junção de itens repetidos e validações |
| `CalculadoraFreteTest` | cada estratégia de frete, frete grátis e adicional interestadual |
| `PagFacilAdapterTest` | conversão para centavos, códigos do SDK e tradução da resposta |
| `PublicadorDeEventosTest` | aviso aos inscritos, cancelamento de inscrição e reação de cada observador |
| `CheckoutFacadeTest` | fluxo completo, estoque insuficiente, pagamento recusado e cobrança em dobro |

## Estrutura do projeto

```text
src/main/java/br/com/dio/checkout
├── Main.java                     demonstração
├── config/ConfiguracaoLoja       Singleton
├── dominio/                      Pedido (Builder), Produto, Cliente, Endereco...
├── frete/                        Strategy + Template Method
├── pagamento/                    Adapter (PagFacilAdapter + SDK simulado)
├── eventos/                      Observer (publicador, e-mail, auditoria)
├── estoque/                      Estoque e o observer BaixaDeEstoque
├── repositorio/                  Repository em memória
├── fachada/                      Facade (CheckoutFacade) e Recibo
└── util/Dinheiro                 arredondamento e formatação em reais
```

## E no Spring Framework?

Os mesmos padrões aparecem prontos no Spring, que é o tema da segunda parte do curso:

| Neste projeto | No Spring |
|---|---|
| `ConfiguracaoLoja.getInstancia()` | todo `@Component`/`@Service` é **singleton** por padrão no contêiner |
| `CheckoutFacade` recebendo `List<CalculadoraFrete>` | o Spring injeta automaticamente todas as implementações de uma interface (**Strategy**) |
| `PublicadorDeEventos` + `PedidoObserver` | `ApplicationEventPublisher` + `@EventListener` (**Observer**) |
| `CheckoutFacade` | um `@Service` que orquestra outros serviços (**Facade**) |
| `PedidoRepository` | `JpaRepository` do Spring Data (**Repository**) |
| `PagFacilAdapter` | clientes HTTP como `RestClient` ou OpenFeign encapsulados atrás de uma interface (**Adapter**) |

## Possíveis evoluções

- Expor o checkout como API REST com Spring Boot, reaproveitando as mesmas classes.
- Persistir os pedidos num banco de dados com um novo `PedidoRepository`.
- Adicionar cupons de desconto com o padrão **Decorator**.
- Consultar o endereço pelo CEP na API do ViaCEP, com mais um **Adapter**.
