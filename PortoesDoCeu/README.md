# Portões do Céu — Sistema Hospitalar (Sprint 2)

Sistema de gestão hospitalar desenvolvido com Spring Boot. Cobre cadastro de pacientes e profissionais, atendimentos (consultas e emergências), internações e quartos, procedimentos cirúrgicos, indicadores e histórico do paciente. Possui API REST em `/api` e interface web em Thymeleaf/JavaScript.

Documentação completa dos endpoints: [docs/API-REST.md](docs/API-REST.md).

## Tecnologias

- Java 25 e Spring Boot 4.1.1
- Spring Web MVC, Spring Data JPA (Hibernate), Bean Validation
- Thymeleaf para as páginas, JavaScript puro para as telas
- MySQL 8 como banco de dados
- JUnit 5 e Spring Boot Test para os testes

## Justificativa técnica do banco de dados (MySQL)

O domínio do hospital é fortemente relacional: pacientes, profissionais, quartos, atendimentos, internações e procedimentos se referenciam o tempo todo. Por isso foi escolhido um banco relacional, o MySQL, pelos motivos abaixo.

- **Modelo relacional**: cada entidade vira uma tabela com chave primária (`cpf` do paciente, `registro` do profissional, `numero` do quarto, `id` dos atendimentos e procedimentos). Consultas com filtros combinados (período, paciente, profissional, status, quarto) são naturais em SQL e são executadas pelo Hibernate sobre essas tabelas.
- **Integridade referencial**: chaves estrangeiras garantem que uma internação só aponte para um paciente e um quarto existentes, e que um atendimento só aponte para um profissional cadastrado. Isso impede registros órfãos. A exclusão de paciente, profissional ou quarto é bloqueada quando há vínculos, e a API responde com `409 Conflict`.
- **Herança SINGLE_TABLE**: `Atendimento` (com `ROTINA`, `ESPECIALIZADA` e `EMERGENCIA` como subtipos), `Profissional` (com `CLINICO`, `ESPECIALISTA` e `CIRURGIAO`) e os tipos de internação e procedimento usam uma única tabela com coluna discriminadora (`dtype` ou equivalente). Assim, as consultas polimórficas são feitas em uma só tabela, sem junções, e o modelo continua fiel às regras de cada subtipo.
- **Transações**: as operações que mudam mais de uma entidade (por exemplo, internar um paciente, que altera a ocupação do quarto e cria o registro de internação, ou dar alta, que libera o quarto para limpeza) são executadas em `@Transactional`. Se uma etapa falhar, tudo é desfeito e o banco não fica inconsistente.
- **Locks**: na reserva de leitos, o `QuartoRepository` e o `PacienteRepository` usam `LockModeType.PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`). Assim, duas internações simultâneas não ocupam o mesmo leito além da capacidade.
- **Maturidade e suporte**: MySQL é amplamente usado, tem driver oficial (Connector/J), é suportado pelo Spring Boot e pode ser hospedado em serviços gerenciados como o Aiven, usado neste projeto.

## Configuração do ambiente

O banco é configurado por variáveis de ambiente, lidas do arquivo `.env` na pasta `PortoesDoCeu/` (o `application.properties` importa esse arquivo de forma opcional).

Crie o arquivo `PortoesDoCeu/.env` com:

```properties
DB_URL=jdbc:mysql://HOST:PORTA/NOME_DO_BANCO?ssl-mode=REQUIRED
DB_USERNAME=seu_usuario
DB_PASSWORD=sua_senha
```

Importante: o `.env` contém credenciais e não deve ser versionado. Ele já está listado no `.gitignore`.

O Hibernate roda com `spring.jpa.hibernate.ddl-auto=update`, então as tabelas são criadas e atualizadas automaticamente na primeira execução.

## Como subir o sistema

Pré-requisitos: JDK 25 e acesso ao banco MySQL configurado no `.env`.

Pela linha de comando, a partir da pasta `PortoesDoCeu/`:

```bash
./mvnw spring-boot:run        # Linux/macOS
mvnw.cmd spring-boot:run      # Windows
```

Pela IDE (IntelliJ), rode a classe `PortoesDoCeuApplication`.

Depois, acesse:
- Interface web: http://localhost:8080
- API: http://localhost:8080/api

## Como rodar os testes

```bash
./mvnw test        # Linux/macOS
mvnw.cmd test      # Windows
```

Os testes de integração (`PortoesDoCeuApplicationTests`) sobem o contexto completo do Spring. Por isso, enquanto os testes usarem o MySQL, é necessário ter o `.env` configurado e o banco acessível.

## Estrutura do projeto

```
src/main/java/com/example/PortoesDoCeu/
├── controller/   endpoints REST (/api/...)
├── service/      regras de negócio e transações
├── repository/   acesso ao banco (Spring Data JPA)
├── model/        entidades e enums
├── dto/          requests e responses da API
└── exception/    exceções de negócio e tratamento global de erros (Problem Details)
src/main/resources/
├── templates/    páginas Thymeleaf
└── static/       CSS, JavaScript e imagens
docs/API-REST.md  documentação dos endpoints
```

## Principais regras de negócio

- **Agenda**: não há sobreposição de horários para o mesmo profissional, o mesmo paciente ou a mesma sala cirúrgica.
- **Internações**: só ocorrem em quartos com leito livre, respeitando a capacidade. Ao sair o último paciente, o quarto vai para limpeza e só volta a ficar livre após a conclusão da limpeza.
- **Procedimentos cirúrgicos**: o cirurgião deve ter área cirúrgica compatível com o tipo da cirurgia.
- **Emergências**: são ordenadas por prioridade (`CRITICA` primeiro).
