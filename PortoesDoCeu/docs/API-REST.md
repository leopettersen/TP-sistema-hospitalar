# API REST â€” PortÃµes do CÃ©u (Sprint 2)

Base URL: `/api`. Os endpoints retornam JSON e erros no formato Problem Details.

## Pacientes
- `GET /pacientes?nome=maria&cpf=123` â€” lista e filtra por nome e/ou CPF (busca parcial; CPF aceita apenas dÃ­gitos).
- `GET /pacientes/{cpf}` - consulta por CPF.
- `GET /pacientes/{cpf}/atendimentos` - lista atendimentos, procedimentos e internacoes do paciente.
- `POST /pacientes` â€” cadastra paciente.
- `PUT /pacientes/{cpf}` â€” atualiza dados sem permitir troca do CPF.
- `DELETE /pacientes/{cpf}` â€” remove paciente; bloqueado se houver internaÃ§Ã£o ativa ou vÃ­nculo referencial.

Exemplo de corpo: `{"cpf":"12345678901","nome":"Maria Silva","dataNascimento":"1990-05-10","telefone":"31999999999","endereco":"Rua A, 10","email":"maria@example.com"}`.

## Profissionais
- `GET /profissionais?nome=ana&categoria=ESPECIALISTA&especialidade=cardio&area=CARDIACA` â€” lista e filtra por nome, categoria (`CLINICO`, `ESPECIALISTA`, `CIRURGIAO`), especialidade (parcial) e/ou Ã¡rea cirÃºrgica (`TipoCirurgia`). Todos os parÃ¢metros sÃ£o opcionais.
- `GET /profissionais/especialidade/{especialidade}` â€” busca especialistas por Ã¡rea.
- `GET /profissionais/cirurgioes/area/{area}` â€” busca cirurgiÃµes por Ã¡rea cirÃºrgica.
- `GET /profissionais/{registro}` â€” consulta por registro.
- `POST /profissionais` â€” cadastra `CLINICO`, `ESPECIALISTA` ou `CIRURGIAO`.
- `PUT /profissionais/{registro}` â€” atualiza sem trocar registro/categoria.
- `DELETE /profissionais/{registro}` â€” remove se nÃ£o houver restriÃ§Ã£o referencial no banco.

Para especialista, informe `especialidade`; para cirurgiÃ£o, informe `areaCirurgica` (enum `TipoCirurgia`).

## Atendimentos e emergÃªncias
- `GET /atendimentos` â€” lista atendimentos e emergÃªncias, ordenadas por horÃ¡rio.
- `GET /atendimentos?status=AGENDADA&modalidade=ROTINA&de=2026-12-01T00:00:00&ate=2026-12-31T23:59:59&cpfPaciente=12345678901&registroProfissional=CRM12345&estagio=AGUARDANDO&ordenarPor=prioridade` - filtra por status, modalidade (`ROTINA`, `ESPECIALIZADA`, `EMERGENCIA`), periodo (inclusivo), paciente, profissional e estagio da emergencia (`AGUARDANDO`, `INICIADO`, `CONCLUIDO`). `ordenarPor=prioridade` ordena emergencias por prioridade decrescente e depois por horario.
- `GET /atendimentos/{id}` â€” consulta atendimento.
- `POST /atendimentos` â€” cria modalidade `ROTINA`, `ESPECIALIZADA` ou `EMERGENCIA`.
- `PATCH /atendimentos/{id}/status` â€” recebe `{"acao":"CONFIRMAR"}`, `INICIAR`, `CONCLUIR`, `CANCELAR` ou `NAO_COMPARECEU` conforme modalidade e regras de transiÃ§Ã£o.

Rotina exige profissional `CLINICO`; especializada exige `ESPECIALISTA` e especialidade compatÃ­vel; emergÃªncia exige prioridade `BAIXA`, `MODERADA`, `ALTA` ou `CRITICA`.

## Quartos
- `GET /quartos?situacao=LIVRE&tipo=UTI&andar=2&disponivel=true` â€” lista e filtra por situaÃ§Ã£o, tipo, andar e disponibilidade (quarto com leito livre e situaÃ§Ã£o `LIVRE`/`OCUPADO`).
- `GET /quartos/disponiveis?tipo=UTI` â€” lista quartos com leitos livres, inclusive parcialmente ocupados.
- `GET /quartos/{numero}` â€” consulta quarto.
- `POST /quartos` â€” cadastra quarto.
- `PUT /quartos/{numero}` â€” atualiza capacidade, tipo, situaÃ§Ã£o e andar.
- `DELETE /quartos/{numero}` â€” remove apenas sem internaÃ§Ãµes vinculadas.
- `PATCH /quartos/{numero}/concluir-limpeza`, `/iniciar-manutencao` e `/concluir-manutencao` â€” controla disponibilidade.

## InternaÃ§Ãµes
- `POST /internacoes` â€” interna paciente em quarto disponÃ­vel.
- `GET /internacoes?ativa=true&de=2026-12-01T00:00:00&ate=2026-12-31T23:59:59&numeroQuarto=202&cpfPaciente=12345678901` â€” lista e filtra. `ativa` tem padrÃ£o `true` (internaÃ§Ãµes ativas); use `false` para altas. `de`/`ate` filtram pela data de entrada.
- `GET /internacoes/{id}` e `GET /internacoes/paciente/{cpf}` â€” consulta.
- `PATCH /internacoes/{id}/alta` â€” recebe `{"dataAlta":"2026-11-10T14:30:00"}`.
- `PATCH /internacoes/{id}/quarto` â€” recebe `{"novoNumeroQuarto":202}`.

A ocupaÃ§Ã£o respeita a capacidade do quarto; ao sair o Ãºltimo paciente, o quarto passa para `EM_LIMPEZA`, e sÃ³ volta a `LIVRE` apÃ³s concluir a limpeza.

## Procedimentos cirÃºrgicos
- `GET /procedimentos` â€” lista procedimentos, ordenados por data prevista.
- `GET /procedimentos?status=AGENDADO&tipoCirurgia=ORTOPEDICA&de=2026-12-01T00:00:00&ate=2026-12-31T23:59:59&cpfPaciente=12345678901&registroCirurgiao=CRM12345` â€” filtra por status, tipo, perÃ­odo (inclusivo), paciente e cirurgiÃ£o.
- `GET /procedimentos/{id}` â€” consulta procedimento por ID.
- `GET /procedimentos/paciente/{cpf}` â€” lista procedimentos do paciente.
- `POST /procedimentos` â€” agenda procedimento cirÃºrgico.
- `PATCH /procedimentos/{id}/status` â€” recebe `{"acao":"INICIAR"}`, `CONCLUIR` ou `CANCELAR`.

Exemplo de corpo: `{"cpfPaciente":"12345678901","registroCirurgiao":"CRM12345","descricao":"Artroscopia do joelho","tipoCirurgia":"ORTOPEDICA","dataHoraPrevista":"2026-12-15T08:30:00","observacoes":"Jejum de 8h"}`.

O profissional informado deve ser um cirurgiÃ£o e a `tipoCirurgia` deve corresponder Ã  Ã¡rea cirÃºrgica dele. TransiÃ§Ãµes vÃ¡lidas: `AGENDADO â†’ EM_ANDAMENTO` (`INICIAR`), `EM_ANDAMENTO â†’ CONCLUIDO` (`CONCLUIR`) e `AGENDADO â†’ CANCELADO` (`CANCELAR`).

## Indicadores
- `GET /indicadores?de=2026-12-01T00:00:00&ate=2026-12-31T23:59:59` â€” retorna contagens agregadas para o dashboard. `de`/`ate` sÃ£o opcionais e filtram atendimentos, emergÃªncias, procedimentos e internaÃ§Ãµes pelo horÃ¡rio de entrada.
- Campos: `pacientes`, `profissionais`, `profissionaisPorCategoria`, `atendimentosAgendados`, `atendimentosRealizados`, `atendimentosPorStatus`, `atendimentosPorModalidade`, `atendimentosPorProfissional`, `emergenciasPorEstagio`, `internacoesAtivas`, `quartosPorSituacao`, `quartosDisponiveis`, `quartosOcupados`, `leitosDisponiveis`, `procedimentosPorStatus` e `proximosAtendimentos` (ate 5, de agora em diante).

Exemplo de resposta:
```json
{
  "pacientes": 34,
  "profissionais": 12,
  "profissionaisPorCategoria": { "CLINICO": 5, "ESPECIALISTA": 4, "CIRURGIAO": 3 },
  "atendimentosAgendados": 20,
  "atendimentosPorStatus": { "AGENDADA": 15, "CONFIRMADA": 5, "CONCLUIDA": 8 },
  "emergenciasPorEstagio": { "AGUARDANDO": 2, "INICIADO": 1 },
  "internacoesAtivas": 5,
  "quartosPorSituacao": { "LIVRE": 10, "OCUPADO": 4, "EM_LIMPEZA": 1 },
  "quartosDisponiveis": 12,
  "leitosDisponiveis": 18,
  "procedimentosPorStatus": { "AGENDADO": 3, "CONCLUIDO": 7 },
  "proximosAtendimentos": []
}
```

## ObservaÃ§Ãµes
- Datas sÃ£o enviadas em ISO-8601 (`yyyy-MM-dd` ou `yyyy-MM-dd'T'HH:mm:ss`).
- Os enums devem ser enviados com os nomes exatos declarados no cÃ³digo.
