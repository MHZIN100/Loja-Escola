# Loja Escola

Projeto acadêmico pessoal de Reginaldo da França Evangelista Neto, estudante de Gestão da Tecnologia da Informação (GTI), exclusivamente educacional e demonstrativo, sem finalidade comercial e não destinado a produção.

## Funcionalidades

- Dashboard com indicadores.
- CRUD de clientes e produtos.
- Consulta de pedidos e relatórios.
- Pesquisa e operações assíncronas com SwingWorker.

## Tecnologias

Java 17, Swing, FlatLaf, MySQL, JDBC e Maven. O projeto foi desenvolvido com integração a MySQL/AWS RDS.

## Execução

Configure um banco MySQL compatível com as consultas em App.java. O ZIP original não contém script SQL. Defina `LOJA_DB_URL` se necessário; para AWS utilize SSL com verificação de identidade e configuração adequada de certificados. Execute `mvn clean compile exec:java`. Informe suas credenciais na janela de login. Não publique credenciais reais.

A execução com banco ativo não foi validada.
