package com.example.mytodoa;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Random;

public class GameView extends View {

    // Размер сетки в клетках
    private static final int COLS = 20;
    private static final int ROWS = 30;

    // Скорость: задержка между шагами в миллисекундах
    private static final long TICK_DELAY = 300;

    // Направления
    private static final int DIR_UP = 0;
    private static final int DIR_DOWN = 1;
    private static final int DIR_LEFT = 2;
    private static final int DIR_RIGHT = 3;

    private int direction = DIR_UP;
    private int nextDirection = DIR_UP;

    private ArrayList<int[]> snake; // координаты {x, y}, голова — индекс 0
    private int[] food;             // координаты еды {x, y}
    private int score = 0;
    private boolean gameOver = false;

    private int cellWidth, cellHeight;
    private final Paint paint = new Paint();
    private final Random random = new Random();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable gameLoop = new Runnable() {
        @Override
        public void run() {
            if (!gameOver) {
                tick();
                handler.postDelayed(this, TICK_DELAY);
            }
        }
    };

    // Колбэк для обновления счёта в Activity
    public interface OnScoreChangedListener {
        void onScoreChanged(int score);
        void onGameOver(int finalScore);
    }

    private OnScoreChangedListener scoreListener;

    public void setOnScoreChangedListener(OnScoreChangedListener listener) {
        this.scoreListener = listener;
    }

    public GameView(Context context) {
        super(context);
        init();
    }

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint.setAntiAlias(true);
        startGame();
    }

    public void startGame() {
        handler.removeCallbacks(gameLoop);

        snake = new ArrayList<>();
        // Голова в центре, хвост уходит вниз
        snake.add(new int[]{COLS / 2, ROWS / 2});
        snake.add(new int[]{COLS / 2, ROWS / 2 + 1});
        snake.add(new int[]{COLS / 2, ROWS / 2 + 2});

        direction = DIR_UP;
        nextDirection = DIR_UP;
        score = 0;
        gameOver = false;

        generateFood();
        if (scoreListener != null) scoreListener.onScoreChanged(score);

        handler.postDelayed(gameLoop, TICK_DELAY);
        invalidate();
    }

    private void generateFood() {
        while (true) {
            int fx = random.nextInt(COLS);
            int fy = random.nextInt(ROWS);
            boolean onSnake = false;
            for (int[] part : snake) {
                if (part[0] == fx && part[1] == fy) {
                    onSnake = true;
                    break;
                }
            }
            if (!onSnake) {
                food = new int[]{fx, fy};
                return;
            }
        }
    }

    private void tick() {
        direction = nextDirection;

        int[] head = snake.get(0);
        int nx = head[0];
        int ny = head[1];

        switch (direction) {
            case DIR_UP: ny--; break;
            case DIR_DOWN: ny++; break;
            case DIR_LEFT: nx--; break;
            case DIR_RIGHT: nx++; break;
        }

        // Проверка выхода за границы
        if (nx < 0 || nx >= COLS || ny < 0 || ny >= ROWS) {
            endGame();
            return;
        }

        // Проверка столкновения с собой
        for (int[] part : snake) {
            if (part[0] == nx && part[1] == ny) {
                endGame();
                return;
            }
        }

        // Добавляем новую голову
        snake.add(0, new int[]{nx, ny});

        // Съели еду?
        if (nx == food[0] && ny == food[1]) {
            score++;
            if (scoreListener != null) scoreListener.onScoreChanged(score);
            generateFood();
        } else {
            // Убираем хвост, если не выросли
            snake.remove(snake.size() - 1);
        }

        invalidate();
    }

    private void endGame() {
        gameOver = true;
        handler.removeCallbacks(gameLoop);
        if (scoreListener != null) scoreListener.onGameOver(score);
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        cellWidth = w / COLS;
        cellHeight = h / ROWS;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (cellWidth == 0 || cellHeight == 0) return;

        // Фон
        canvas.drawColor(Color.parseColor("#121212"));

        // Еда
        paint.setColor(Color.parseColor("#FF5252"));
        canvas.drawRect(
                food[0] * cellWidth + 2,
                food[1] * cellHeight + 2,
                (food[0] + 1) * cellWidth - 2,
                (food[1] + 1) * cellHeight - 2,
                paint
        );

        // Змейка
        for (int i = 0; i < snake.size(); i++) {
            int[] part = snake.get(i);
            paint.setColor(i == 0 ? Color.parseColor("#76FF03") : Color.parseColor("#00C853"));
            canvas.drawRect(
                    part[0] * cellWidth + 1,
                    part[1] * cellHeight + 1,
                    (part[0] + 1) * cellWidth - 1,
                    (part[1] + 1) * cellHeight - 1,
                    paint
            );
        }

        // Надпись при проигрыше
        if (gameOver) {
            paint.setColor(Color.WHITE);
            paint.setTextSize(60f);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("Игра окончена!", getWidth() / 2f, getHeight() / 2f, paint);
        }
    }

    // Управление свайпами
    private float touchStartX, touchStartY;

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                touchStartX = event.getX();
                touchStartY = event.getY();
                return true;

            case MotionEvent.ACTION_UP:
                float dx = event.getX() - touchStartX;
                float dy = event.getY() - touchStartY;

                if (Math.abs(dx) < 40 && Math.abs(dy) < 40) {
                    // Это был тап, не свайп
                    return true;
                }

                if (Math.abs(dx) > Math.abs(dy)) {
                    // Горизонтальный свайп
                    if (dx > 0 && direction != DIR_LEFT) nextDirection = DIR_RIGHT;
                    else if (dx < 0 && direction != DIR_RIGHT) nextDirection = DIR_LEFT;
                } else {
                    // Вертикальный свайп
                    if (dy > 0 && direction != DIR_UP) nextDirection = DIR_DOWN;
                    else if (dy < 0 && direction != DIR_DOWN) nextDirection = DIR_UP;
                }
                return true;
        }
        return super.onTouchEvent(event);
    }

    // Останавливаем игру при сворачивании приложения
    public void pauseGame() {
        handler.removeCallbacks(gameLoop);
    }

    public void resumeGame() {
        if (!gameOver) {
            handler.removeCallbacks(gameLoop);
            handler.postDelayed(gameLoop, TICK_DELAY);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        handler.removeCallbacks(gameLoop);
    }
}