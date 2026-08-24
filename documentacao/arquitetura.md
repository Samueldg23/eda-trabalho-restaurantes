# Documentação da arquitetura

Disciplina: Sistemas Baseados em Eventos e Mensageria Distribuída
Professor: Rômulo F. Douro
Tema: Proposta 01, Sistema de Gestão de Reservas de Restaurantes
Aluno: Samuel Duarte Gomes

Diagramas:
![alt text](image.png)
![alt text](image-1.png)
## 1. Introdução

O sistema simula as reservas de um restaurante. O cliente pede uma reserva, o sistema
verifica se tem mesa livre e avisa se foi confirmada ou recusada.

Separei em três serviços. O jeito mais comum de ligar eles seria por chamadas REST, um
chamando o outro direto. O problema é que os serviços ficam presos entre si. O serviço de
reservas teria que saber o endereço dos outros dois, e se o serviço de notificação
estivesse fora do ar a reserva do cliente falharia, mesmo tendo mesa disponível.

Com eventos isso não acontece. Cada serviço publica o que aconteceu e quem tiver interesse
escuta. Se um serviço cair, a mensagem fica guardada na fila e ele processa quando voltar.

O ponto negativo é que a resposta não sai pronta na hora. A reserva nasce com status
PENDENTE e só depois de alguns instantes vira CONFIRMADA. Para reserva de restaurante isso
não atrapalha.

## 2. Arquitetura

São três serviços, cada um com o próprio banco H2.

**reserva-service (porta 8081)**
Tem a API REST. Recebe o pedido, salva no banco com status PENDENTE e publica o evento.
Também escuta o resultado para atualizar o status da reserva.

**disponibilidade-service (porta 8082)**
Guarda as mesas do restaurante. Escuta o evento de reserva criada, procura uma mesa livre
e publica o resultado.

**notificacao-service (porta 8083)**
Escuta o resultado e avisa o cliente. O envio é simulado por log, como no exercício que
fizemos em aula.

O diagrama de componentes está no arquivo `arquitetura.png`.

### Fluxo dos eventos

1. Cliente faz POST /api/reservas
2. reserva-service salva com status PENDENTE e já responde 201
3. reserva-service publica ReservaCriadaEvent na exchange reservas.topic, com a routing key reserva.criada
4. A mensagem cai na fila disponibilidade.queue, que tem o binding reserva.*
5. disponibilidade-service procura a menor mesa livre que caiba o grupo
6. Se achou, marca a mesa como ocupada. Se não achou, recusa
7. disponibilidade-service publica ReservaConfirmadaEvent na exchange reservas.fanout
8. Como a exchange é fanout, a mesma mensagem chega em duas filas ao mesmo tempo
9. reserva-service atualiza o status da reserva no banco dele
10. notificacao-service monta a mensagem e grava no banco dele

O desenho desse fluxo está no arquivo `fluxo-eventos.png`.

### Regra das mesas

O salão tem 6 mesas, com 2, 2, 4, 4, 6 e 8 lugares. A busca pega sempre a menor mesa que
serve, para não gastar a mesa de 8 lugares com duas pessoas. Se nenhuma mesa comporta o
grupo, a reserva é recusada. Uma reserva para 9 pessoas ou mais sempre vai ser recusada.

## 3. Decisões técnicas

### Por que RabbitMQ e não Kafka

O volume aqui é baixo, algumas reservas por hora, e não preciso guardar o histórico dos
eventos para reprocessar depois. O que eu precisava era de roteamento, mandar a mensagem
para filas diferentes dependendo do caso, Kafka faria mais sentido se fosse um volume muito grande de dados com
necessidade de replay.

### Por que topic e fanout

A topic (reservas.topic) serve para escolher quem recebe. Hoje só publico reserva.criada, mas se depois eu
criar reserva.alterada a mesma fila já recebe, sem precisar mexer no binding.

A fanout (reservas.fanout) serve quando todo mundo precisa saber. O disponibilidade-service
publica uma vez só e a mensagem chega nas duas filas. Ele não precisa saber quantos
serviços estão escutando.

### JSON e as classes de evento

As mensagens vão em JSON. Uso o JacksonJsonMessageConverter pra converter, ele tá no RabbitMQConfig.

O conversor grava o nome da classe num cabeçalho da mensagem. Por isso as classes de
evento ficam no pacote br.edu.reservas.evento nos serviços que usam elas, com o mesmo
nome de pacote. Se o pacote for diferente, o consumidor não consegue montar o objeto e dá
erro.

Copiei as classes de evento entre os serviços em vez de criar uma biblioteca
compartilhada. Assim cada serviço continua sendo um projeto separado, que roda sozinho.
A desvantagem é que se eu mudar um evento tenho que mudar nos dois lugares.

As datas viajam como texto, tipo "2026-08-25T20:00". Deixei assim porque data em Java com
JSON dá problema de formatação.

### Um banco para cada serviço

Cada serviço tem o próprio banco H2 em arquivo e nenhum lê a tabela do outro. Se o
reserva-service pudesse ler a tabela de mesas direto, o desacoplamento não seria de
verdade, porque qualquer mudança naquela tabela quebraria ele.

### Tratamento de erros

Em dois lugares.

Na API, o ReservaService valida os dados e lança IllegalArgumentException. O
ReservaController captura e devolve 400 com a mensagem, em vez de estourar um erro 500.
Nesse caso nenhum evento é publicado.

Nos consumidores, antes de processar eu confiro se o evento veio com os campos que
preciso. Se não veio, gravo um aviso no log e ignoro, para o serviço não quebrar.

## 4. Eventos

O sistema tem dois eventos.

### ReservaCriadaEvent

Publicado pelo reserva-service na exchange reservas.topic, com a routing key
reserva.criada. Quem consome é o disponibilidade-service.

Campos
reservaId (Long): ID da reserva no reserva-service.
clienteNome (String): Nome do cliente.
clienteEmail (String): E-mail que vai receber a notificação depois.
quantidadePessoas (Integer): Usado para escolher a mesa.
dataHora (String): Data e hora da reserva, em texto.
Exemplo
{
  "reservaId": 1,
  "clienteNome": "Samuel Duarte",
  "clienteEmail": "samuel@email.com",
  "quantidadePessoas": 4,
  "dataHora": "2026-08-25T20:00"
}

### ReservaConfirmadaEvent

Publicado pelo disponibilidade-service na exchange reservas.fanout. Como é fanout, não
tem routing key. Quem consome são o reserva-service e o notificacao-service, cada um pela
sua fila.

Campos
reservaId (Long): ID da reserva.
clienteNome (String): Nome do cliente.
clienteEmail (String): Para quem vai a notificação.
status (String): CONFIRMADA ou RECUSADA.
mesaNumero (Integer): Número da mesa. Vem null quando recusada.
mensagem (String): Explicação do resultado.
Exemplo
{
  "reservaId": 1,
  "clienteNome": "Samuel Duarte",
  "clienteEmail": "samuel@email.com",
  "status": "CONFIRMADA",
  "mesaNumero": 3,
  "mensagem": "Mesa 3 reservada (4 lugares)"
}

### Status da reserva

A reserva começa PENDENTE. Depois do evento de resposta ela vira CONFIRMADA, se tinha
mesa, ou RECUSADA, se não tinha.

## 5. Endpoints

O único serviço com API é o reserva-service, porque é por ele que o fluxo começa.

Endpoints
POST /api/reservas: cria a reserva e publica o evento. Retorna 201 ou 400 se os dados estiverem errados.
GET /api/reservas: lista as reservas.
Corpo do POST
{
  "clienteNome": "Samuel Duarte",
  "clienteEmail": "samuel@email.com",
  "quantidadePessoas": 4,
  "dataHora": "2026-08-25T20:00"
}

Os outros dois serviços não têm endpoint de negócio. O disponibilidade-service não tem rota para reservar mesa de propósito: a única forma de ocupar uma mesa é pelo evento.

Para visualizar os dados dos serviços, foi utilizado o console do H2.

H2 Console
reserva-service
Console: http://localhost:8081/h2-console
JDBC URL: jdbc:h2:file:./data/reservadb
disponibilidade-service
Console: http://localhost:8082/h2-console
JDBC URL: jdbc:h2:file:./data/disponibilidadedb
notificacao-service
Console: http://localhost:8083/h2-console
JDBC URL: jdbc:h2:file:./data/notificacaodb

Usuário: sa
Senha: sem senha

## 6. Configuração

### RabbitMQ

O RabbitMQ sobe pelo docker-compose.yml que está na raiz do projeto, com a imagem
rabbitmq:3-management-alpine. Usuário e senha admin.

A porta 5672 é a que os serviços usam para conectar. A 15672 é a tela de gerenciamento no
navegador.

Coloquei um volume no compose para as filas não sumirem quando eu derrubo o container, e
um healthcheck para o Docker só marcar o container como pronto quando o RabbitMQ responde.

    docker compose up -d
    docker compose ps
    docker compose down

### Serviços

Os três application.properties são iguais, mudando apenas a porta e o nome do banco.

Configuração do RabbitMQ
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=admin
spring.rabbitmq.password=admin
Configuração do banco
spring.datasource.url=jdbc:h2:file:./data/reservadb
spring.jpa.hibernate.ddl-auto=update
spring.h2.console.enabled=true
Configuração de cada serviço

reserva-service

Porta: 8081
Banco: reservadb
Fila: reserva.status.queue

disponibilidade-service

Porta: 8082
Banco: disponibilidadedb
Fila: disponibilidade.queue

notificacao-service

Porta: 8083
Banco: notificacaodb
Fila: notificacao.queue
RabbitMQ

As exchanges e filas não são criadas manualmente. Cada serviço declara, na classe RabbitMQConfig, os recursos de que precisa. O Spring cria esses recursos no RabbitMQ quando o serviço é iniciado.

Declarar a mesma exchange em mais de um serviço não causa problema. O RabbitMQ ignora a segunda declaração quando ela possui a mesma configuração.

### Ordem para subir

Os consumidores primeiro, depois o produtor. As filas são criadas pelos consumidores. Se o
produtor publicar antes da fila existir, a mensagem se perde, porque exchange não guarda
mensagem.

Ordem: notificacao-service, disponibilidade-service, reserva-service.

### Tecnologias

Tecnologias
Java: 21
Spring Boot: 4.1.1
Spring AMQP: 4.1.1
Spring Web: versão gerenciada pelo Spring Boot
Spring Data JPA: versão gerenciada pelo Spring Boot
H2: 2.4
Lombok: versão gerenciada pelo Spring Boot
RabbitMQ: 3, utilizando a imagem 3-management-alpine
Maven: 3.9

## 7. O que ficou de fora

Algumas coisas eu simplifiquei de propósito, para o trabalho continuar focado na
mensageria:

A mesa fica ocupada para sempre depois que é reservada. Não controlo por data e horário.

O envio do e-mail e do SMS é só um log.

Não tem login nem autenticação nas APIs.

Não implementei cancelamento de reserva.

## 8. Conclusão

O sistema mostra na prática o que a gente viu na disciplina. Nenhum serviço chama o outro
por HTTP, então dá para derrubar um sem quebrar os outros. A API responde na hora e o
processamento continua por trás. E os dois tipos de exchange resolvem coisas diferentes: a
topic escolhe quem recebe, a fanout manda para todo mundo.

O preço disso é a consistência eventual, a reserva fica um tempinho PENDENTE, e fica mais
difícil acompanhar o caminho de uma mensagem, que foi justamente um dos desafios da EDA
que vimos na primeira aula.
