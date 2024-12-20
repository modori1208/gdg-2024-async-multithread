package me.momoiro;

import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JOptionPane;
import javax.swing.SwingConstants;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;

/**
 * GDG 비동기 & 멀티스레드 예제
 */
public final class Main implements Executor {

    public static void main(final String... args) throws InterruptedException {
        //<editor-fold desc="GUI 생성" defaultstate="collapsed">
        final JFrame frame = new JFrame("동기 및 비동기 처리 예제");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(400, 300);
        frame.setLayout(new GridLayout(5, 1));

        final JLabel timeLabel = new JLabel("Time: ", SwingConstants.CENTER);
        final JLabel tickLabel = new JLabel("Ticks: ", SwingConstants.CENTER);

        final Font font = new Font("Arial", Font.BOLD, 16);
        timeLabel.setFont(font);
        tickLabel.setFont(font);

        frame.add(timeLabel);
        frame.add(tickLabel);

        final JRadioButton radio1 = new JRadioButton("동기식 처리");
        final JRadioButton radio2 = new JRadioButton("비동기식 처리 (싱글스레드)");
        final JRadioButton radio3 = new JRadioButton("비동기식 처리 (멀티스레드)");
        final ButtonGroup group = new ButtonGroup();
        group.add(radio1);
        group.add(radio2);
        group.add(radio3);

        final JPanel radioPanel = new JPanel();
        radioPanel.setLayout(new FlowLayout());
        radioPanel.add(radio1);
        radioPanel.add(radio2);
        radioPanel.add(radio3);

        frame.add(radioPanel);

        final JButton mainButton = new JButton("작업 실행");
        frame.add(mainButton);

        frame.setVisible(true);
        //</editor-fold>

        final Main instance = new Main(timeLabel, tickLabel);
        mainButton.addActionListener(e -> {
            // 동기식 처리 (1ms 작업을 500개)
            if (radio1.isSelected()) {
                instance.execute(() -> {
                    for (int i = 0; i < 500; i++) {
                        instance.task();
                    }
                });
            }

            // 비동기식 처리 (싱글스레드 / 작업을 나눠서 처리하기)
            else if (radio2.isSelected()) {
                instance.execute(new Runnable() {

                    private int count;

                    @Override
                    public void run() {
                        if (++count <= 50) {
                            instance.execute(() -> {
                                for (int i = 0; i < 10; i++) {
                                    instance.task();
                                }
                                instance.execute(this);
                            });
                        }
                    }
                });
            }

            // 비동기식 처리 (멀티스레드)
            else if (radio3.isSelected()) {
                CompletableFuture
                    .runAsync(() -> {
                        for (int i = 0; i < 500; i++) {
                            instance.task();
                        }
                    })
                    .thenAcceptAsync(_u -> {
                        //JOptionPane.showMessageDialog(frame, "작업 완료!");
                    }, instance);
            }
        });

        /* 메인 스레드 동작 시작 */
        while (true) {
            final long startTime = System.currentTimeMillis();

            instance.mainTick();
            instance.scheduledRunnables.addAll(instance.pendingRunnables);
            instance.pendingRunnables.clear();

            // 대기 중인 작업 실행
            Runnable runnable;
            do {
                runnable = instance.scheduledRunnables.peek();
                if (runnable != null) {
                    instance.scheduledRunnables.remove().run();
                }
            } while (runnable != null);

            // 다음 틱 예약
            final long endTime = System.currentTimeMillis();
            final long wait = Math.max(50 - (endTime - startTime), 0);
            if (wait > 0) {
                Thread.sleep(wait);
            }
        }
    }

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private final Queue<Runnable> pendingRunnables = new ConcurrentLinkedQueue<>();
    private final Queue<Runnable> scheduledRunnables = new ConcurrentLinkedQueue<>();
    private final JLabel timeLabel;
    private final JLabel tickLabel;
    private int tickCount;
    private int taskCount;

    public Main(final JLabel timeLabel, final JLabel tickLabel) {
        this.timeLabel = timeLabel;
        this.tickLabel = tickLabel;
    }

    @Override
    public void execute(final Runnable runnable) {
        this.pendingRunnables.add(runnable);
    }

    public void mainTick() {
        final LocalDateTime now = LocalDateTime.now();

        this.timeLabel.setText("Time: " + now.format(Main.FORMATTER));
        this.tickLabel.setText("Ticks: " + (++this.tickCount) + " / Tasks: " + this.taskCount);
    }

    public void task() {
        try {
            this.taskCount++;
            Thread.sleep(1);
        } catch (final InterruptedException exception) {
            throw new RuntimeException(exception);
        }
    }
}
