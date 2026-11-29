package br.com.lojaescola;

import com.formdev.flatlaf.FlatDarkLaf;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class App extends JFrame {
    private static final String DEFAULT_URL = "jdbc:mysql://127.0.0.1:3306/loja_escola?sslMode=PREFERRED&connectTimeout=10000&socketTimeout=20000&serverTimezone=America/Bahia";
    private static final String URL = envOrDefault("LOJA_DB_URL", DEFAULT_URL);
    private static String dbUser;
    private static String dbPassword;

    private static String envOrDefault(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }
    private final JPanel content = new JPanel(new BorderLayout());
    private final Color navy = new Color(13, 13, 15);
    private final Color blue = new Color(212, 166, 58);
    private final Color red = new Color(186, 37, 48);
    private final Color surface = new Color(25, 25, 29);
    private final Color border = new Color(64, 54, 39);
    private final Color text = new Color(242, 234, 218);

    private static Connection db() throws SQLException {
        if (dbUser == null || dbUser.isBlank() || dbPassword == null || dbPassword.isBlank()) {
            throw new SQLException("Credenciais não informadas. Feche e abra o aplicativo para entrar novamente.");
        }
        return DriverManager.getConnection(URL, dbUser, dbPassword);
    }

    private static boolean solicitarLogin() {
        JTextField usuario = new JTextField(22);
        JPasswordField senha = new JPasswordField(22);
        JPanel formulario = new JPanel(new GridLayout(2, 2, 10, 10));
        formulario.add(new JLabel("Usuário MySQL:"));
        formulario.add(usuario);
        formulario.add(new JLabel("Senha MySQL:"));
        formulario.add(senha);
        int escolha = JOptionPane.showConfirmDialog(null, formulario,
                "Loja Escola | Entrar no MySQL", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (escolha != JOptionPane.OK_OPTION) return false;
        dbUser = usuario.getText().trim();
        char[] caracteres = senha.getPassword();
        dbPassword = new String(caracteres);
        java.util.Arrays.fill(caracteres, '\0');
        senha.setText("");
        if (dbUser.isBlank() || dbPassword.isBlank()) {
            JOptionPane.showMessageDialog(null, "Informe o usuário e a senha.");
            return false;
        }
        try (Connection teste = db()) {
            return true;
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Falha ao conectar ao MySQL: " + e.getMessage(),
                    "Erro de conexão", JOptionPane.ERROR_MESSAGE);
            dbPassword = null;
            return false;
        }
    }

    private final Map<String,JButton> links = new LinkedHashMap<>();
    private String pagina;
    private final JLabel rodape = new JLabel(" ");
    public App() {
        super("Loja Escola | Gestão");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1120, 700);
        setMinimumSize(new Dimension(940, 550));
        setLocationRelativeTo(null);
        JPanel main = new JPanel(new BorderLayout());
        main.add(sidebar(), BorderLayout.WEST);
        content.setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));
        content.setBackground(new Color(18, 18, 21));
        main.add(content, BorderLayout.CENTER);
        rodape.setBorder(BorderFactory.createEmptyBorder(8,24,8,24));
        main.add(rodape, BorderLayout.SOUTH);
        setContentPane(main);
        navigate("Dashboard");
    }

    private JPanel sidebar() {
        JPanel bar = new JPanel();
        bar.setLayout(new BoxLayout(bar, BoxLayout.Y_AXIS));
        bar.setBackground(navy);
        bar.setPreferredSize(new Dimension(215, 0));
        bar.setBorder(BorderFactory.createEmptyBorder(26, 14, 20, 14));
        JLabel brand = new JLabel("  LOJA ESCOLA");
        brand.setForeground(blue);
        brand.setFont(new Font("SansSerif", Font.BOLD, 20));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        bar.add(brand);
        bar.add(Box.createVerticalStrut(36));
        for (String page : new String[]{"Dashboard", "Produtos", "Clientes", "Pedidos", "Relatórios"}) {
            JButton b = new JButton("  " + page);
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setFont(new Font("SansSerif", Font.PLAIN, 15));
            b.setForeground(text);
            b.setBackground(navy);
            b.setFocusPainted(false);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            links.put(page, b);
            b.setBorder(BorderFactory.createEmptyBorder(13, 12, 13, 8));
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.addActionListener(e -> navigate(page));
            bar.add(b);
            bar.add(Box.createVerticalStrut(7));
        }
        return bar;
    }

    private JLabel heading(String title) {
        JLabel label = new JLabel(title);
        label.setFont(new Font("SansSerif", Font.BOLD, 27));
        label.setForeground(blue);
        return label;
    }

    private JPanel panel() {
        JPanel p = new JPanel(new BorderLayout(12, 16));
        p.setOpaque(false);
        return p;
    }

    private SwingWorker<DefaultTableModel, Void> carregamento;
    private String consulta(String page) {
        return switch (page) {
            case "Dashboard" -> "SELECT (SELECT COUNT(*) FROM clientes), (SELECT COUNT(*) FROM produtos), (SELECT COUNT(*) FROM pedidos), (SELECT COALESCE(SUM(i.quantidade*i.preco_unitario),0) FROM pedidos p JOIN itens_pedido i ON p.id_pedido=i.id_pedido WHERE p.status IN ('PAGO','ENVIADO'))";
            case "Produtos" -> "SELECT id_produto AS ID, nome AS Produto, id_categoria AS Categoria, preco AS Preço, estoque AS Estoque FROM produtos ORDER BY id_produto";
            case "Clientes" -> "SELECT id_cliente AS ID, nome AS Nome, email AS Email, cidade AS Cidade, uf AS UF, data_cadastro AS Cadastro FROM clientes ORDER BY id_cliente DESC";
            case "Pedidos" -> "SELECT p.id_pedido AS Pedido,c.nome AS Cliente,p.data_pedido AS Data,p.status AS Status,COALESCE(SUM(i.quantidade*i.preco_unitario),0) AS Total FROM pedidos p JOIN clientes c ON p.id_cliente=c.id_cliente LEFT JOIN itens_pedido i ON p.id_pedido=i.id_pedido GROUP BY p.id_pedido,c.nome,p.data_pedido,p.status ORDER BY p.id_pedido DESC";
            default -> "SELECT pr.nome AS Produto,COALESCE(SUM(CASE WHEN p.status IN ('PAGO','ENVIADO') THEN i.quantidade ELSE 0 END),0) AS Unidades FROM produtos pr LEFT JOIN itens_pedido i ON pr.id_produto=i.id_produto LEFT JOIN pedidos p ON i.id_pedido=p.id_pedido GROUP BY pr.id_produto,pr.nome ORDER BY Unidades DESC";
        };
    }

    private void navigate(String page) {
        pagina = page;
        links.forEach((nome, botao) -> {
            botao.setBackground(nome.equals(page) ? blue : navy);
            botao.setForeground(nome.equals(page) ? navy : text);
        });
        rodape.setText("Consultando " + page + "…");
        if (carregamento != null) carregamento.cancel(true);
        content.removeAll();
        content.add(heading(page), BorderLayout.NORTH);
        content.add(new JLabel("Carregando dados…"), BorderLayout.CENTER);
        content.revalidate();
        content.repaint();
        carregamento = new SwingWorker<>() {
            @Override protected DefaultTableModel doInBackground() throws SQLException {
                return query(consulta(page));
            }

            @Override protected void done() {
                if (this != carregamento || isCancelled()) return;
                content.removeAll();
                try {
                    DefaultTableModel dados = get();
                    rodape.setText("Última consulta   " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")));
                    switch (page) {
                        case "Dashboard" -> dashboard(dados);
                        case "Produtos" -> records("produtos", dados);
                        case "Clientes" -> records("clientes", dados);
                        case "Pedidos" -> orders(dados);
                        default -> reports(dados);
                    }
                } catch (java.util.concurrent.ExecutionException e) {
                    JTextArea erro = new JTextArea("Falha ao carregar " + page + ": " + e.getCause().getMessage());
                    erro.setLineWrap(true);
                    erro.setWrapStyleWord(true);
                    erro.setEditable(false);
                    rodape.setText("Consulta interrompida");
                    content.add(erro);
                    JButton repetir = new JButton("Tentar novamente");
                    repetir.addActionListener(ev -> navigate(page));
                    content.add(repetir, BorderLayout.SOUTH);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                content.revalidate();
                content.repaint();
            }
        };
        carregamento.execute();
    }

    private void dashboard(DefaultTableModel dados) {
        JPanel p = panel();
        p.add(heading("Visão geral"), BorderLayout.NORTH);
        JPanel cards = new JPanel(new GridLayout(2, 2, 18, 18));
        cards.setOpaque(false);
        cards.add(stat("Clientes", dados.getValueAt(0, 0).toString()));
        cards.add(stat("Produtos", dados.getValueAt(0, 1).toString()));
        cards.add(stat("Pedidos", dados.getValueAt(0, 2).toString()));
        cards.add(stat("Faturamento", java.text.NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(dados.getValueAt(0, 3))));
        p.add(cards, BorderLayout.CENTER);
        JPanel atalhos = new JPanel(new FlowLayout(FlowLayout.LEADING));
        atalhos.setOpaque(false);
        for (String destino : new String[]{"Clientes","Produtos","Pedidos"}) {
            JButton abrir = new JButton("Abrir " + destino.toLowerCase(Locale.ROOT));
            abrir.addActionListener(evento -> navigate(destino));
            atalhos.add(abrir);
        }
        p.add(atalhos, BorderLayout.SOUTH);
        content.add(p);
    }

    private JPanel stat(String title, String value) {
        JPanel card = new JPanel(new GridLayout(2, 1));
        card.setBackground(surface);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(border), BorderFactory.createEmptyBorder(24, 26, 24, 26)));
        JLabel t = new JLabel(title);
        t.setFont(new Font("SansSerif", Font.PLAIN, 16));
        t.setForeground(text);
        JLabel v = new JLabel(value);
        v.setForeground(blue);
        v.setFont(new Font("SansSerif", Font.BOLD, 32));
        card.add(t);
        card.add(v);
        return card;
    }

    private DefaultTableModel query(String sql) throws SQLException {
        try (Connection c = db(); PreparedStatement s = c.prepareStatement(sql); ResultSet r = s.executeQuery()) {
            ResultSetMetaData m = r.getMetaData();
            String[] cols = new String[m.getColumnCount()];
            for (int i = 0; i < cols.length; i++) cols[i] = m.getColumnLabel(i + 1);
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int row, int column) { return false; }
            };
            while (r.next()) {
                Object[] row = new Object[cols.length];
                for (int i = 0; i < row.length; i++) row[i] = r.getObject(i + 1);
                model.addRow(row);
            }
            return model;
        }
    }

    private JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(38);
        t.setBackground(surface);
        t.setForeground(text);
        t.setSelectionBackground(new Color(98, 28, 36));
        t.setSelectionForeground(Color.WHITE);
        t.setGridColor(border);
        t.getTableHeader().setBackground(navy);
        t.getTableHeader().setForeground(blue);
        t.setShowVerticalLines(false);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        t.setAutoCreateRowSorter(true);
        return t;
    }

    private void records(String entity, DefaultTableModel dados) {
        boolean products = entity.equals("produtos");
        JPanel p = panel();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(heading(products ? "Produtos" : "Clientes"), BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        JButton add = new JButton(products ? "+ Produto" : "+ Cliente");
        JButton edit = new JButton("Editar");
        JButton del = new JButton("Excluir");
        JButton refresh = new JButton("Atualizar");
        for (JButton button : new JButton[]{add, edit, del, refresh}) {
            button.setFocusPainted(false);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.setBackground(button == add ? blue : surface);
            button.setForeground(button == add ? navy : button == del ? new Color(250,150,150) : text);
            button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(button == del ? red : border),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
            actions.add(button);
        }
        top.add(actions, BorderLayout.EAST);
        p.add(top, BorderLayout.NORTH);
        JTable t = table(dados);
        p.add(new JScrollPane(t), BorderLayout.CENTER);
        p.add(busca(t), BorderLayout.SOUTH);
        edit.setEnabled(false);
        del.setEnabled(false);
        t.getSelectionModel().addListSelectionListener(ev -> {
            edit.setEnabled(t.getSelectedRow() >= 0);
            del.setEnabled(t.getSelectedRow() >= 0);
        });
        add.addActionListener(e -> form(entity, null, null));
        edit.addActionListener(e -> {
            int row = t.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(this, "Selecione um registro."); return; }
            int indice = t.convertRowIndexToModel(row);
            String[] valores = new String[dados.getColumnCount()-1];
            for (int i=0; i<valores.length; i++) valores[i] = Objects.toString(dados.getValueAt(indice,i+1),"");
            form(entity, ((Number)dados.getValueAt(indice,0)).intValue(), valores);
        });
        del.addActionListener(e -> {
            int row = t.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(this, "Selecione um registro."); return; }
            int id = ((Number)t.getModel().getValueAt(t.convertRowIndexToModel(row), 0)).intValue();
            if (JOptionPane.showConfirmDialog(this, "Excluir o registro " + id + "?", "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            String statement = products ? "DELETE FROM produtos WHERE id_produto=?" : "DELETE FROM clientes WHERE id_cliente=?";
            gravar(statement, new Object[]{id});
        });
        refresh.addActionListener(e -> navigate(products ? "Produtos" : "Clientes"));
        content.add(p);
    }

    private void form(String entity, Integer id, String[] valores) {
        boolean products = entity.equals("produtos");
        String[] labels = products ? new String[]{"Nome", "ID da categoria", "Preço", "Estoque"} : new String[]{"Nome", "Email", "Cidade", "UF", "Data de cadastro (AAAA-MM-DD)"};
        JTextField[] fields = new JTextField[labels.length];
        JPanel form = new JPanel(new GridLayout(labels.length, 2, 10, 10));
        form.setBackground(surface);
        for (int i = 0; i < labels.length; i++) {
            fields[i] = new JTextField(20);
            form.add(new JLabel(labels[i])); form.add(fields[i]);
        }
        if (valores != null) {
            for (int i=0; i<fields.length; i++) fields[i].setText(valores[i]);
        } else if (!products) fields[4].setText(LocalDate.now().toString());
        while (true) {
        if (JOptionPane.showConfirmDialog(this, form, id == null ? "Novo registro" : "Editar registro", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        String sql;
        if (products) sql = id == null ? "INSERT INTO produtos(nome,id_categoria,preco,estoque) VALUES (?,?,?,?)" : "UPDATE produtos SET nome=?,id_categoria=?,preco=?,estoque=? WHERE id_produto=?";
        else sql = id == null ? "INSERT INTO clientes(nome,email,cidade,uf,data_cadastro) VALUES (?,?,?,?,?)" : "UPDATE clientes SET nome=?,email=?,cidade=?,uf=?,data_cadastro=? WHERE id_cliente=?";
        try {
            Object[] args = new Object[fields.length + (id == null ? 0 : 1)];
            for (int i=0; i<fields.length; i++) {
                String valor = fields[i].getText().trim();
                if (valor.isEmpty()) throw new IllegalArgumentException("Preencha " + labels[i] + ".");
                args[i] = valor;
            }
            if (products) {
                args[1] = Integer.valueOf(args[1].toString());
                BigDecimal preco = new BigDecimal(args[2].toString().replace(',','.'));
                int estoque = Integer.parseInt(args[3].toString());
                if (preco.signum() <= 0 || estoque < 0) throw new IllegalArgumentException("Confira o preço e o estoque.");
                args[2] = preco;
                args[3] = estoque;
            } else {
                if (!args[1].toString().matches("[^ @]+@[^ @]+[.][^ @]+")) throw new IllegalArgumentException("Confira o e-mail.");
                args[3] = args[3].toString().toUpperCase(Locale.ROOT);
                if (!args[3].toString().matches("[A-Z]{2}")) throw new IllegalArgumentException("Use duas letras para a UF.");
                args[4] = java.sql.Date.valueOf(LocalDate.parse(args[4].toString()));
            }
            if (id != null) args[fields.length] = id;
            gravar(sql, args);
            return;
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Confira os campos", JOptionPane.WARNING_MESSAGE);
        }
        }
    }

    private void gravar(String sql, Object[] args) {
        JDialog espera = new JDialog(this, "Salvando alteração", true);
        JProgressBar progresso = new JProgressBar();
        progresso.setIndeterminate(true);
        espera.add(progresso);
        espera.setSize(300,80);
        espera.setLocationRelativeTo(this);
        espera.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        new SwingWorker<Integer,Void>() {
            protected Integer doInBackground() throws SQLException {
                try (Connection c = db(); PreparedStatement comando = c.prepareStatement(sql)) {
                    for (int i=0; i<args.length; i++) comando.setObject(i+1,args[i]);
                    return comando.executeUpdate();
                }
            }
            protected void done() {
                espera.dispose();
                try {
                    if (get() == 0) JOptionPane.showMessageDialog(App.this,"Nenhum registro alterado.");
                    navigate(pagina);
                } catch (java.util.concurrent.ExecutionException e) {
                    JOptionPane.showMessageDialog(App.this, e.getCause().getMessage(),"Falha ao gravar",JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
        }.execute();
        espera.setVisible(true);
    }

    private JPanel busca(JTable tabela) {
        JPanel filtros = panel();
        JTextField campo = new JTextField();
        campo.putClientProperty("JTextField.placeholderText","Buscar na tabela…");
        JLabel total = new JLabel();
        javax.swing.table.TableRowSorter<javax.swing.table.TableModel> sorter =
            new javax.swing.table.TableRowSorter<>(tabela.getModel());
        tabela.setRowSorter(sorter);
        Runnable filtrar = () -> {
            String termo = campo.getText().trim();
            sorter.setRowFilter(termo.isEmpty() ? null : RowFilter.regexFilter("(?iu)" + java.util.regex.Pattern.quote(termo)));
            total.setText(tabela.getRowCount() + " de " + tabela.getModel().getRowCount());
        };
        campo.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filtrar.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filtrar.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filtrar.run(); }
        });
        filtrar.run();
        filtros.add(campo,BorderLayout.CENTER);
        filtros.add(total,BorderLayout.EAST);
        return filtros;
    }

    private void orders(DefaultTableModel dados) {
        JPanel p = panel();
        p.add(heading("Pedidos"), BorderLayout.NORTH);
        JTable tabela = table(dados);
        p.add(new JScrollPane(tabela), BorderLayout.CENTER);
        p.add(busca(tabela), BorderLayout.SOUTH);
        content.add(p);
    }

    private void reports(DefaultTableModel dados) {
        JPanel p = panel();
        p.add(heading("Vendas por produto"), BorderLayout.NORTH);
        JTable tabela = table(dados);
        p.add(new JScrollPane(tabela), BorderLayout.CENTER);
        p.add(busca(tabela), BorderLayout.SOUTH);
        content.add(p);
    }

    public static void main(String[] args) {
        FlatDarkLaf.setup();
        UIManager.put("Table.showHorizontalLines", false);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Panel.background", new Color(25, 25, 29));
        UIManager.put("OptionPane.background", new Color(25, 25, 29));
        UIManager.put("Table.selectionBackground", new Color(98, 28, 36));
        UIManager.put("Component.focusColor", new Color(212, 166, 58));
        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 12);
        SwingUtilities.invokeLater(() -> {
            if (solicitarLogin()) new App().setVisible(true);
        });
    }
}
