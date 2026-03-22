/*
  批量修改文件名工具（Java Swing 版）
  支持多类型文件过滤、正则/普通替换、递归子目录、区分大小写
  中文界面，功能与原PyQt5/Qt版一致
*/

import javax.swing.*;
import javax.swing.filechooser.FileSystemView;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.ArrayList;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

public class BatchRenameTool extends JFrame {
    private JTextField dirField;
    private JButton browseBtn;
    private JCheckBox subdirCheck;
    private JComboBox<String> searchCombo;
    private JComboBox<String> replaceCombo;
    private JCheckBox caseCheck;
    private JComboBox<String> typeCombo;
    private JButton startBtn;
    private JTextArea logArea;

    public BatchRenameTool() {
        setTitle("批量修改文件名 V2.0 (Java版)");
        setSize(700, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // 目录选择
        JLabel dirLabel = new JLabel("文件目录：");
        dirField = new JTextField();
        browseBtn = new JButton("浏览…");
        browseBtn.addActionListener(e -> browseDir());

        // 包含子目录
        subdirCheck = new JCheckBox("包含子目录");

        // 查找/替换
        JLabel searchLabel = new JLabel("查找：");
        searchCombo = new JComboBox<>();
        searchCombo.setEditable(true);
        JLabel replaceLabel = new JLabel("替换成：");
        replaceCombo = new JComboBox<>();
        replaceCombo.setEditable(true);

        // 区分大小写
        caseCheck = new JCheckBox("区分大小写");

        // 文件类型
        JLabel typeLabel = new JLabel("文件类型：");
        typeCombo = new JComboBox<>();
        typeCombo.setEditable(true);
        typeCombo.addItem("*.*");
        typeCombo.setSelectedItem("*.txt;*.jpg;*.png;*.*");

        // 开始替换按钮
        startBtn = new JButton("开始替换");
        startBtn.addActionListener(e -> startReplace());

        // 日志输出
        logArea = new JTextArea();
        logArea.setEditable(false);
        JScrollPane logScroll = new JScrollPane(logArea);

        // 说明栏
        JLabel descLabel = new JLabel("说明：查找或替换指定目录下的文件名中的字符，可以修改扩展名。查找内容以 r/ 开头视为正则表达式。");

        // 布局
        JPanel topPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 1;
        topPanel.add(dirLabel, gbc);
        gbc.gridx = 1; gbc.weightx = 1.0; gbc.gridwidth = 2;
        topPanel.add(dirField, gbc);
        gbc.gridx = 3; gbc.weightx = 0; gbc.gridwidth = 1;
        topPanel.add(browseBtn, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        topPanel.add(subdirCheck, gbc);
        gbc.gridx = 1;
        topPanel.add(searchLabel, gbc);
        gbc.gridx = 2;
        topPanel.add(searchCombo, gbc);
        gbc.gridx = 3;
        topPanel.add(replaceLabel, gbc);
        gbc.gridx = 4;
        topPanel.add(replaceCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        topPanel.add(caseCheck, gbc);
        gbc.gridx = 1;
        topPanel.add(typeLabel, gbc);
        gbc.gridx = 2;
        topPanel.add(typeCombo, gbc);
        gbc.gridx = 4;
        topPanel.add(startBtn, gbc);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(logScroll, BorderLayout.CENTER);
        mainPanel.add(descLabel, BorderLayout.SOUTH);

        setContentPane(mainPanel);
    }

    private void browseDir() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle("选择文件夹");
        chooser.setCurrentDirectory(FileSystemView.getFileSystemView().getHomeDirectory());
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            dirField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void startReplace() {
        logArea.setText("");
        String dirPath = dirField.getText().trim();
        if (dirPath.isEmpty() || !(new File(dirPath).isDirectory())) {
            log("请选择有效的文件目录！");
            return;
        }
        String searchText = (String)searchCombo.getEditor().getItem();
        String replaceText = (String)replaceCombo.getEditor().getItem();
        String[] fileTypes = typeCombo.getEditor().getItem().toString().replace("；", ";").split(";");
        ArrayList<String> typeList = new ArrayList<>();
        for (String ft : fileTypes) {
            ft = ft.trim();
            if (!ft.isEmpty()) typeList.add(ft);
        }
        if (typeList.isEmpty()) typeList.add("*.*");
        boolean includeSubdir = subdirCheck.isSelected();
        boolean caseSensitive = caseCheck.isSelected();

        // 正则模式：查找内容以 r/ 开头
        boolean isRegex = searchText.startsWith("r/");
        Pattern pattern;
        try {
            if (isRegex) {
                String regex = searchText.substring(2);
                pattern = caseSensitive ? Pattern.compile(regex) : Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
            } else {
                String regex = Pattern.quote(searchText);
                pattern = caseSensitive ? Pattern.compile(regex) : Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
            }
        } catch (Exception e) {
            log("正则表达式错误：" + e.getMessage());
            return;
        }

        // 遍历文件
        ArrayList<File> fileList = new ArrayList<>();
        collectFiles(new File(dirPath), typeList, includeSubdir, fileList);

        if (fileList.isEmpty()) {
            log("未找到匹配的文件类型。");
            return;
        }

        int count = 0;
        for (File file : fileList) {
            String filename = file.getName();
            Matcher matcher = pattern.matcher(filename);
            String newFilename = matcher.replaceAll(replaceText);
            if (!newFilename.equals(filename)) {
                File newFile = new File(file.getParent(), newFilename);
                if (file.renameTo(newFile)) {
                    log(filename + " → " + newFilename);
                    count++;
                } else {
                    log("重命名失败：" + filename);
                }
            } else {
                log(filename + " 未匹配，无需更改");
            }
        }
        log("替换完成，共修改 " + count + " 个文件。");
    }

    private void collectFiles(File dir, ArrayList<String> typeList, boolean recursive, ArrayList<File> fileList) {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (file.isFile() && matchType(file.getName(), typeList)) {
                fileList.add(file);
            } else if (file.isDirectory() && recursive) {
                collectFiles(file, typeList, true, fileList);
            }
        }
    }

    private boolean matchType(String filename, ArrayList<String> typeList) {
        if (typeList.contains("*.*")) return true;
        for (String pattern : typeList) {
            if (pattern.startsWith("*.")) {
                String ext = pattern.substring(1).toLowerCase();
                if (filename.toLowerCase().endsWith(ext)) return true;
            } else if (pattern.equals(filename)) {
                return true;
            }
        }
        return false;
    }

    private void log(String msg) {
        String time = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
        logArea.append("[" + time + "] " + msg + "\n");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new BatchRenameTool().setVisible(true);
        });
    }
}
