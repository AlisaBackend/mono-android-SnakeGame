package com.example.mytodoa;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TextView tvScore;
    private GameView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvScore = findViewById(R.id.tvScore);
        gameView = findViewById(R.id.gameView);
        Button btnRestart = findViewById(R.id.btnRestart);

        gameView.setOnScoreChangedListener(new GameView.OnScoreChangedListener() {
            @Override
            public void onScoreChanged(int score) {
                tvScore.setText("Счёт: " + score);
            }

            @Override
            public void onGameOver(int finalScore) {
                Toast.makeText(MainActivity.this,
                        "Игра окончена! Счёт: " + finalScore,
                        Toast.LENGTH_LONG).show();
            }
        });

        btnRestart.setOnClickListener(v -> gameView.startGame());
    }

    @Override
    protected void onPause() {
        super.onPause();
        gameView.pauseGame();
    }

    @Override
    protected void onResume() {
        super.onResume();
        gameView.resumeGame();
    }
}