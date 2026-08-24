# Sistema de Reservas de Restaurantes

Trabalho da disciplina Sistemas Baseados em Eventos e Mensageria Distribuída
Professor: Rômulo F. Douro
Tema: Proposta 01, Gestão de Reservas de Restaurantes
Aluno: Samuel Duarte Gomes

São três microsserviços que conversam só por eventos no RabbitMQ, usando duas exchanges
de tipos diferentes, topic e fanout. Cada serviço tem o próprio banco H2.

## Como funciona

O cliente faz um POST no reserva-service. Ele salva a reserva com status PENDENTE,
responde na hora e publica um evento na exchange reservas.topic.

O disponibilidade-service escuta esse evento, procura uma mesa livre e publica o resultado
na exchange reservas.fanout. Como é fanout, a mesma mensagem chega em duas filas ao mesmo
tempo: uma do reserva-service, que atualiza o status da reserva, e outra do
notificacao-service, que avisa o cliente.

Os três serviços

reserva-service (porta 8081): tem a API REST, publica o evento e recebe o resultado.
disponibilidade-service (porta 8082): consome o evento, escolhe a mesa e publica o resultado.
notificacao-service (porta 8083): consome o resultado e notifica o cliente.

## O que precisa ter instalado

Java 21
Maven 3.9 ou mais novo
Docker Desktop, e no Windows também o WSL2
curl, Postman ou Insomnia para testar a API

## Como rodar

### 1. Subir o RabbitMQ

Na raiz do projeto:

    docker compose up -d

A tela de gerenciamento fica em http://localhost:15672, usuário admin e senha admin.

### 2. Subir os serviços

Abra três terminais e suba nesta ordem. Os consumidores vêm primeiro porque são eles que
criam as filas. Se o produtor publicar antes da fila existir, a mensagem se perde.

    cd notificacao-service
    mvn spring-boot:run

    cd disponibilidade-service
    mvn spring-boot:run

    cd reserva-service
    mvn spring-boot:run

### 3. Criar uma reserva

    curl.exe -X POST http://localhost:8081/api/reservas -H "Content-Type: application/json" -d '{"clienteNome":"Samuel Duarte","clienteEmail":"samuel@email.com","quantidadePessoas":4,"dataHora":"2026-08-25T20:00"}'

A resposta vem com HTTP 201 e o status PENDENTE, porque nesse momento o reserva-service
ainda não sabe se tem mesa livre:

    {
      "id": 1,
      "clienteNome": "Samuel Duarte",
      "clienteEmail": "samuel@email.com",
      "quantidadePessoas": 4,
      "dataHora": "2026-08-25T20:00",
      "status": "PENDENTE",
      "mesaNumero": null
    }

### 4. Conferir os logs

reserva-service

    Reserva salva no banco -> id=1 cliente=Samuel Duarte pessoas=4
    EVENTO PUBLICADO -> exchange=reservas.topic routingKey=reserva.criada reservaId=1
    EVENTO RECEBIDO -> reservaId=1 status=CONFIRMADA mesa=3
    Banco atualizado -> reserva 1 agora esta CONFIRMADA

disponibilidade-service

    EVENTO RECEBIDO -> reservaId=1 cliente=Samuel Duarte pessoas=4
    RESERVA CONFIRMADA -> Mesa 3 reservada (4 lugares)
    EVENTO PUBLICADO -> exchange=reservas.fanout (fanout, vai para todas as filas ligadas)

notificacao-service

    EVENTO RECEBIDO -> reservaId=1 status=CONFIRMADA
    [EMAIL] para samuel@email.com
    Ola Samuel Duarte, sua reserva esta CONFIRMADA. Mesa 3 reservada (4 lugares)
    Notificacao salva no banco

### 5. Conferir os dados

Para ver as reservas:

    curl.exe http://localhost:8081/api/reservas

Agora o status é CONFIRMADA e o mesaNumero está preenchido.

Para ver os bancos dos outros dois serviços, use o console do H2 no navegador. Usuário sa,
sem senha.

reserva-service
Console: http://localhost:8081/h2-console
JDBC URL: jdbc:h2:file:./data/reservadb

disponibilidade-service
Console: http://localhost:8082/h2-console
JDBC URL: jdbc:h2:file:./data/disponibilidadedb

notificacao-service
Console: http://localhost:8083/h2-console
JDBC URL: jdbc:h2:file:./data/notificacaodb

### 6. Conferir no RabbitMQ

Em http://localhost:15672:

Na aba Exchanges, clicando em reservas.topic, a parte de Bindings mostra a fila
disponibilidade.queue ligada com a chave reserva.*

Clicando em reservas.fanout aparecem duas filas ligadas nela. É a parte mais importante
de mostrar, porque é a prova de que um publish só chega em dois consumidores.

Na aba Queues aparecem as três filas: disponibilidade.queue, notificacao.queue e
reserva.status.queue.

## Outros testes

Reserva recusada. O salão tem 6 mesas e a maior é de 8 lugares, então essa é recusada:

    curl.exe -X POST http://localhost:8081/api/reservas -H "Content-Type: application/json" -d '{"clienteNome":"Grupo Grande","clienteEmail":"grupo@email.com","quantidadePessoas":10,"dataHora":"2026-08-25T20:00"}'

Dados inválidos. Retorna 400 e nenhum evento é publicado:

    curl.exe -X POST http://localhost:8081/api/reservas -H "Content-Type: application/json" -d '{"clienteNome":"","quantidadePessoas":0}'

A resposta é a mensagem de erro do próprio serviço:

    {"erro":"O nome do cliente e obrigatorio"}