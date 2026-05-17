package ui.viewmodel;

import domain.model.TrackedAccount;
import domain.model.User;
import domain.repository.TrackedAccountRepository;
import domain.repository.UserRepository;
import infrastructure.crawl.CodeforcesCrawler;
import infrastructure.crawl.VjudgeCrawler;
import infrastructure.database.repository.JdbcSubmissionRepository;
import infrastructure.database.repository.JdbcTrackedAccountRepository;
import infrastructure.database.repository.JdbcUserRepository;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import service.dto.UserManagementView;
import service.usecase.GetUserSummaryUseCase;
import service.usecase.GetSubmissionDetailUseCase;
import service.usecase.CrawlSubmissionsUseCase;
import service.usecase.RegisterTrackedAccountUseCase;
import service.usecase.RegisterUserUseCase;
import ui.controller.UserController;
import java.util.ArrayList;
import java.util.Comparator;

public class UserManagement extends JPanel {
    private final UserController userController;
    private final CrawlSubmissionsUseCase crawlSubmissionsUseCase;
    private final UserRepository userRepository;
    private final TrackedAccountRepository trackedAccountRepository;
    private final GetUserSummaryUseCase getUserSummaryUseCase;
    private final GetSubmissionDetailUseCase getSubmissionDetailUseCase;
    private List<User> cachedUsers;

    private JTextField txtName;
    private JTextField txtNick;
    private JComboBox<String> cmbNT;
    private JComboBox<String> cmbSort;
    private JCheckBox cbStatus;
    private JButton btnSave;
    private JButton btnClear;
    private JButton btnDelete;
    private JButton btnCrawlAll;
    private JButton btnStopCrawl;
    private JLabel lblCrawlStatus;
    private JTable table;
    private DefaultTableModel tableModel;
    private Long selectedTrackedAccountId;
    private static final int COLUMN_USER_ID_HIDDEN = 5;
    private SwingWorker<Void, String> crawlWorker;
    private final java.util.concurrent.atomic.AtomicBoolean stopRequested = new java.util.concurrent.atomic.AtomicBoolean(false);
    private javax.swing.Timer stopStatusTimer;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | javax.swing.UnsupportedLookAndFeelException e) {
                System.err.println("[UserManagement] Không thể thiết lập giao diện hệ điều hành: " + e.getMessage());
            }

            JFrame frame = new JFrame("Code Analyzer - Quản lý Tài khoản");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(900, 560);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(new UserManagement());
            frame.setVisible(true);
        });
    }

    public UserManagement() {
        this(createDefaultController(), createDefaultCrawlerUseCase(), new JdbcUserRepository(), new JdbcTrackedAccountRepository());
    }

    public UserManagement(UserController userController) {
        this(userController, null, null, null);
    }

    public UserManagement(
        UserController userController,
        CrawlSubmissionsUseCase crawlSubmissionsUseCase,
        UserRepository userRepository,
        TrackedAccountRepository trackedAccountRepository
    ) {
        this.userController = userController;
        this.crawlSubmissionsUseCase = crawlSubmissionsUseCase;
        this.userRepository = userRepository;
        this.trackedAccountRepository = trackedAccountRepository;
        this.getUserSummaryUseCase = createUserSummaryUseCase();
        this.getSubmissionDetailUseCase = createSubmissionDetailUseCase();

        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        add(createTopPanel(), BorderLayout.NORTH);
        add(createScrollPanel(), BorderLayout.CENTER);

        wireEvents();
        loadTrackedAccountsAsync();
    }

    private static UserController createDefaultController() {
        JdbcUserRepository userRepository = new JdbcUserRepository();
        JdbcTrackedAccountRepository trackedAccountRepository = new JdbcTrackedAccountRepository();
        return new UserController(
            new RegisterUserUseCase(userRepository),
            new RegisterTrackedAccountUseCase(userRepository, trackedAccountRepository),
            userRepository,
            trackedAccountRepository
        );
    }

    private static CrawlSubmissionsUseCase createDefaultCrawlerUseCase() {
        JdbcTrackedAccountRepository trackedAccountRepository = new JdbcTrackedAccountRepository();
        return new CrawlSubmissionsUseCase(
            trackedAccountRepository,
            new JdbcSubmissionRepository(),
            new CodeforcesCrawler(3),
            new VjudgeCrawler(3)
        );
    }

    private GetUserSummaryUseCase createUserSummaryUseCase() {
        if (userRepository == null || trackedAccountRepository == null) {
            return null;
        }
        return new GetUserSummaryUseCase(
            userRepository,
            new JdbcSubmissionRepository(),
            new infrastructure.database.repository.JdbcEvaluationResultRepository(),
            new infrastructure.database.repository.JdbcAnalysisTagRepository()
        );
    }

    private GetSubmissionDetailUseCase createSubmissionDetailUseCase() {
        return new GetSubmissionDetailUseCase(new infrastructure.database.repository.JdbcAnalysisResultRepository());
    }

    private JPanel createTopPanel() {
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(new TitledBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY), "Thông tin tài khoản OJ"));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 15);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        txtName = new JTextField(20);
        txtNick = new JTextField(20);
        cmbNT = new JComboBox<>(new String[] {"Codeforces", "Vjudge"});
        cbStatus = new JCheckBox("Active", true);

        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Tên hiển thị:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0;
        formPanel.add(txtName, gbc);

        gbc.gridx = 2; gbc.gridy = 0;
        formPanel.add(new JLabel("Nền tảng:"), gbc);
        gbc.gridx = 3; gbc.gridy = 0;
        formPanel.add(cmbNT, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Nick/Handle:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1;
        formPanel.add(txtNick, gbc);

        gbc.gridx = 2; gbc.gridy = 1;
        formPanel.add(new JLabel("Trạng thái:"), gbc);
        gbc.gridx = 3; gbc.gridy = 1;
        formPanel.add(cbStatus, gbc);

        JPanel actionPanel = new JPanel();
        actionPanel.setLayout(new BoxLayout(actionPanel, BoxLayout.Y_AXIS));
        actionPanel.setBackground(Color.WHITE);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.setBackground(Color.WHITE);
        btnClear = new JButton("Làm mới");
        btnDelete = new JButton("Xóa đã chọn");
        btnCrawlAll = new JButton("Cào dữ liệu mới");
        btnSave = new JButton("Lưu / Cập nhật");
        buttonPanel.add(btnClear);
        buttonPanel.add(btnDelete);
        buttonPanel.add(btnCrawlAll);
        buttonPanel.add(btnSave);

        JPanel sortPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        sortPanel.setBackground(Color.WHITE);
        sortPanel.add(new JLabel("Sắp xếp:"));
        cmbSort = new JComboBox<>(new String[] {"Tên (A-Z)", "User ID (Tăng dần)", "Ngày tạo (Mới nhất)"});
        sortPanel.add(cmbSort);
        
        btnStopCrawl = new JButton("Dừng crawl");
        btnStopCrawl.setEnabled(false);
        sortPanel.add(btnStopCrawl);

        lblCrawlStatus = new JLabel("Chưa chạy cào dữ liệu mới.");

        actionPanel.add(buttonPanel);
        actionPanel.add(sortPanel);
        actionPanel.add(lblCrawlStatus);

        topPanel.add(formPanel, BorderLayout.CENTER);
        topPanel.add(actionPanel, BorderLayout.SOUTH);
        return topPanel;
    }

    private JScrollPane createScrollPanel() {
        String[] columnNames = {"ID", "Tên hiển thị", "Nền tảng", "Handle", "Trạng thái", "UserIdHidden"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setRowHeight(25);
        
        table.removeColumn(table.getColumnModel().getColumn(COLUMN_USER_ID_HIDDEN));

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(new TitledBorder("Danh sách tài khoản đang theo dõi"));
        return scrollPane;
    }

    private void wireEvents() {
        btnSave.addActionListener(e -> onSaveClicked());
        btnClear.addActionListener(e -> onClearClicked());
        btnDelete.addActionListener(e -> onDeleteClicked());
        btnCrawlAll.addActionListener(e -> onCrawlAllClicked());
        cmbSort.addActionListener(e -> onSortChanged());
        btnStopCrawl.addActionListener(e -> onStopCrawlClicked());
        
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    onTableDoubleClick();
                }
            }
        });
        table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent event) {
                if (!event.getValueIsAdjusting()) {
                    onTableSelectionChanged();
                }
            }
        });
    }

    private void onSaveClicked() {
        String displayName = txtName.getText().trim();
        String platform = String.valueOf(cmbNT.getSelectedItem());
        String handle = txtNick.getText().trim();
        boolean active = cbStatus.isSelected();

        if (handle.isEmpty()) {
            showError("Vui lòng nhập nick/handle.");
            return;
        }

        setBusyState(true);
        SwingWorker<TrackedAccount, Void> worker = new SwingWorker<TrackedAccount, Void>() {
            @Override
            protected TrackedAccount doInBackground() {
                return userController.registerTrackedAccount(selectedTrackedAccountId, displayName, platform, handle, active);
            }

            @Override
            protected void done() {
                try {
                    TrackedAccount saved = get();
                    selectedTrackedAccountId = saved.id();
                    txtName.setText(displayName.isBlank() ? handle : displayName);
                    txtNick.setText(saved.handle());
                    cmbNT.setSelectedItem(saved.platform());
                    cbStatus.setSelected(saved.isActive());
                    loadTrackedAccountsAsync();
                    JOptionPane.showMessageDialog(UserManagement.this, "Đã lưu tài khoản theo dõi.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    showError("Không thể lưu tài khoản theo dõi: " + ex.getMessage());
                } finally {
                    setBusyState(false);
                }
            }
        };
        worker.execute();
    }

    private void onClearClicked() {
        selectedTrackedAccountId = null;
        txtName.setText("");
        txtNick.setText("");
        cmbNT.setSelectedIndex(0);
        cbStatus.setSelected(true);
        table.clearSelection();
    }

    private void onDeleteClicked() {
        int[] selectedRows = table.getSelectedRows();
        if (selectedRows == null || selectedRows.length == 0) {
            showError("Vui lòng chọn ít nhất một tài khoản để xóa.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Bạn có chắc muốn xóa " + selectedRows.length + " tài khoản theo dõi?",
            "Xác nhận",
            JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        setBusyState(true);
        SwingWorker<Integer, Void> worker = new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() {
                List<Long> ids = new java.util.ArrayList<>();
                for (int row : selectedRows) {
                    ids.add(asLong(tableModel.getValueAt(row, 0)));
                }
                return userController.deleteTrackedAccounts(ids);
            }

            @Override
            protected void done() {
                try {
                    int deleted = get();
                    loadTrackedAccountsAsync();
                    onClearClicked();
                    JOptionPane.showMessageDialog(UserManagement.this,
                        "Đã xóa " + deleted + " tài khoản theo dõi.",
                        "Thành công",
                        JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    showError("Không thể xóa tài khoản: " + ex.getMessage());
                } finally {
                    setBusyState(false);
                }
            }
        };
        worker.execute();
    }

    private void onCrawlAllClicked() {
        if (crawlSubmissionsUseCase == null || userRepository == null) {
            showError("Chưa cấu hình crawl toàn hệ thống.");
            return;
        }

        if (!crawlSubmissionsUseCase.tryStartSession()) {
            System.out.println("[UI] Crawl skipped because another crawl is running.");
            lblCrawlStatus.setText("Đang có phiên crawl khác.");
            return;
        }

        setBusyState(true);
        btnStopCrawl.setEnabled(true);
        stopRequested.set(false);
        SwingWorker<Void, String> worker = new SwingWorker<Void, String>() {
            @Override
            protected Void doInBackground() {
                List<User> users = userRepository.findAll();
                if (users == null || users.isEmpty()) {
                    publish("Không có user nào để cào dữ liệu.");
                    return null;
                }

                int total = users.size();
                int index = 0;
                for (User user : users) {
                    if (isCancelled() || stopRequested.get()) {
                        publish("Đã dừng crawl");
                        break;
                    }

                    if (user == null || user.id() == null) {
                        continue;
                    }
                    index++;
                    publish("Đang cào tài khoản " + index + "/" + total + " (User #" + user.id() + ")...");
                    try {
                        crawlSubmissionsUseCase.execute(user.id(), 30);
                    } catch (Exception ex) {
                        publish("Lỗi cào User #" + user.id() + ": " + ex.getMessage());
                    }
                }

                if (!isCancelled() && !stopRequested.get()) {
                    publish("Hoàn tất cào dữ liệu mới cho " + total + " user.");
                }
                
                return null;
            }

            @Override
            protected void process(List<String> chunks) {
                if (chunks != null && !chunks.isEmpty()) {
                    lblCrawlStatus.setText(chunks.get(chunks.size() - 1));
                }
            }

            @Override
            protected void done() {
                try {
                    if (isCancelled() || stopRequested.get()) {
                        showStoppedStatus();
                    }
                } finally {
                    crawlSubmissionsUseCase.finishSession();
                    stopRequested.set(false);
                    setBusyState(false);
                    btnStopCrawl.setEnabled(false);
                }
            }
        };
        crawlWorker = worker;
        worker.execute();
    }

    private void onSortChanged() {
        if (cachedUsers == null || cachedUsers.isEmpty()) {
            return;
        }

        String selected = String.valueOf(cmbSort.getSelectedItem());
        List<User> sortedUsers = new ArrayList<>(cachedUsers);
        if ("Tên (A-Z)".equals(selected)) {
            
            sortedUsers.sort(Comparator.comparing(User::displayName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        } else if ("User ID (Tăng dần)".equals(selected)) {
            
            sortedUsers.sort(Comparator.comparing(User::id, Comparator.nullsLast(Long::compareTo)));
        } else {
            
            sortedUsers.sort(Comparator.comparing(User::createdAt, Comparator.nullsLast(Comparator.reverseOrder())));
        }

        populateTable(buildRowsFromUsers(sortedUsers));
    }

    private void onTableSelectionChanged() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            return;
        }

        selectedTrackedAccountId = asLong(tableModel.getValueAt(selectedRow, 0));
        txtName.setText(String.valueOf(tableModel.getValueAt(selectedRow, 1)));
        cmbNT.setSelectedItem(String.valueOf(tableModel.getValueAt(selectedRow, 2)));
        txtNick.setText(String.valueOf(tableModel.getValueAt(selectedRow, 3)));
        cbStatus.setSelected("Active".equalsIgnoreCase(String.valueOf(tableModel.getValueAt(selectedRow, 4))));
    }

    private void onStopCrawlClicked() { 
        if (crawlWorker != null && !crawlWorker.isDone()) { 
            stopRequested.set(true);
            crawlSubmissionsUseCase.stop();
            crawlWorker.cancel(true); 
            System.out.println("[UI] Stop requested by user.");
            lblCrawlStatus.setText("Đang yêu cầu dừng crawl..."); 
        } 
    }

    private void showStoppedStatus() {
        if (stopStatusTimer != null && stopStatusTimer.isRunning()) {
            stopStatusTimer.stop();
        }

        lblCrawlStatus.setText("Đã dừng crawl.");
        stopStatusTimer = new javax.swing.Timer(5000, event -> {
            lblCrawlStatus.setText("Chưa chạy cào dữ liệu mới.");
        });
        stopStatusTimer.setRepeats(false);
        stopStatusTimer.start();
    }
    
    private void loadTrackedAccountsAsync() {
        setBusyState(true);
        SwingWorker<List<UserManagementView>, Void> worker = new SwingWorker<List<UserManagementView>, Void>() {
            private List<User> users;

            @Override
            protected List<UserManagementView> doInBackground() {
                if (userRepository != null) {
                    users = userRepository.findAll();
                }
                return userController.listTrackedAccounts();
            }

            @Override
            protected void done() {
                try {
                    cachedUsers = users;
                    populateTable(get());
                } catch (Exception ex) {
                    showError("Không thể tải danh sách tài khoản: " + ex.getMessage());
                } finally {
                    setBusyState(false);
                }
            }
        };
        worker.execute();
    }

    private List<UserManagementView> buildRowsFromUsers(List<User> users) {
        List<UserManagementView> rows = new ArrayList<>();
        if (users == null || trackedAccountRepository == null) {
            return rows;
        }

        for (User user : users) {
            if (user == null || user.id() == null) {
                continue;
            }

            List<TrackedAccount> accounts = trackedAccountRepository.findByUserId(user.id());
            if (accounts == null) {
                continue;
            }

            for (TrackedAccount account : accounts) {
                if (account == null) {
                    continue;
                }
                rows.add(new UserManagementView(
                    account.id(),
                    user.id(),
                    user.displayName(),
                    account.platform(),
                    account.handle(),
                    account.isActive()
                ));
            }
        }
        return rows;
    }

    private void populateTable(List<UserManagementView> rows) {
        tableModel.setRowCount(0);
        if (rows == null) {
            return;
        }

        for (UserManagementView row : rows) {
            tableModel.addRow(new Object[] {
                row.id(),
                row.Name(),
                row.NenTang(),
                row.Nick(),
                row.Status() ? "Active" : "Inactive",
                row.userId()
            });
        }
    }

    private void onTableDoubleClick() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }

        int modelRow = table.convertRowIndexToModel(viewRow);
        Long userId = asLong(tableModel.getValueAt(modelRow, COLUMN_USER_ID_HIDDEN));
        if (userId == null) {
            showError("Không tìm thấy User ID cho dòng đã chọn.");
            return;
        }

        
        if (getUserSummaryUseCase == null || getSubmissionDetailUseCase == null) {
            showError("Chưa cấu hình UseCase cho Báo cáo sơ lược.");
            return;
        }

        UserSummaryDialog dialog = new UserSummaryDialog(
            SwingUtilities.getWindowAncestor(this),
            userId,
            getUserSummaryUseCase,
            getSubmissionDetailUseCase
        );
        dialog.setVisible(true);
    }
    
    private Long asLong(Object value) {
        if (value == null) {
            return null;
        }

        if (value instanceof Number number) {
            return number.longValue();
        }

        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void setBusyState(boolean busy) {
        btnSave.setEnabled(!busy);
        btnClear.setEnabled(!busy);
        btnDelete.setEnabled(!busy);
        btnCrawlAll.setEnabled(!busy);
        cmbSort.setEnabled(!busy);
        table.setEnabled(!busy);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Lỗi", JOptionPane.ERROR_MESSAGE);
    }
}
