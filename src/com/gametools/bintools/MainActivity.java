package com.gametools.bintools;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

public class MainActivity extends Activity {

    // Коды запросов для ActivityResult
    private static final int REQ_SELECT_BIN_SOURCE = 101;
    private static final int REQ_SELECT_TXT_OUT_DIR = 102;
    private static final int REQ_SELECT_TXT_SOURCE = 103;
    private static final int REQ_SELECT_BIN_OUT_DIR = 104;
    private static final int REQ_PERMISSIONS = 201;

    // Элементы интерфейса
    private Button btnSelectBinSource, btnSelectTxtOutDir;
    private Button btnSelectTxtSource, btnSelectBinOutDir;
    private Button btnConvert;
    private TextView tvSelectedBinSource, tvSelectedTxtOutDir;
    private TextView tvSelectedTxtSource, tvSelectedBinOutDir;
    private TextView tvStatus, tvConsoleLog;
    private LinearLayout layoutProgress;
    private ProgressBar progressBar;

    // Переменные для хранения выбранных путей
    private String selectedBinSourcePath = "";
    private String selectedTxtOutDirPath = "";
    private String selectedTxtSourcePath = "";
    private String selectedBinOutDirPath = "";

    // Режим работы: 1 - Bin2Hex, 2 - Hex2Bin
    private int conversionMode = 0;

    // Хэндлер для безопасного обновления интерфейса из фоновых потоков
    private Handler uiHandler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Инициализация элементов UI из activity_main.xml
        btnSelectBinSource = (Button) findViewById(R.id.btnSelectBinSource);
        btnSelectTxtOutDir = (Button) findViewById(R.id.btnSelectTxtOutDir);
        btnSelectTxtSource = (Button) findViewById(R.id.btnSelectTxtSource);
        btnSelectBinOutDir = (Button) findViewById(R.id.btnSelectBinOutDir);
        btnConvert = (Button) findViewById(R.id.btnConvert);

        tvSelectedBinSource = (TextView) findViewById(R.id.tvSelectedBinSource);
        tvSelectedTxtOutDir = (TextView) findViewById(R.id.tvSelectedTxtOutDir);
        tvSelectedTxtSource = (TextView) findViewById(R.id.tvSelectedTxtSource);
        tvSelectedBinOutDir = (TextView) findViewById(R.id.tvSelectedBinOutDir);
        tvStatus = (TextView) findViewById(R.id.tvStatus);
        tvConsoleLog = (TextView) findViewById(R.id.tvConsoleLog);

        layoutProgress = (LinearLayout) findViewById(R.id.layoutProgress);
        progressBar = (ProgressBar) findViewById(R.id.progressBar);

        setupUiHandler();
        setupClickListeners();
        checkStoragePermissions();
    }

    // Проверка разрешений на чтение/запись для Android 6.0+ (API 23)
    private void checkStoragePermissions() {
        if (Build.VERSION.SDK_INT >= 23) {
            String writePermission = "android.permission.WRITE_EXTERNAL_STORAGE";
            String readPermission = "android.permission.READ_EXTERNAL_STORAGE";
            if (checkSelfPermission(writePermission) != PackageManager.PERMISSION_GRANTED
				|| checkSelfPermission(readPermission) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{writePermission, readPermission}, REQ_PERMISSIONS);
            }
        }
    }

    private void setupClickListeners() {
        btnSelectBinSource.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Intent intent = new Intent(MainActivity.this, FilePickerActivity.class);
					intent.putExtra(FilePickerActivity.EXTRA_MODE, FilePickerActivity.MODE_SELECT_PAK); 
					startActivityForResult(intent, REQ_SELECT_BIN_SOURCE);
				}
			});
        btnSelectTxtOutDir.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Intent intent = new Intent(MainActivity.this, FilePickerActivity.class);
					intent.putExtra(FilePickerActivity.EXTRA_MODE, FilePickerActivity.MODE_SELECT_DIR);
					startActivityForResult(intent, REQ_SELECT_TXT_OUT_DIR);
				}
			});

        btnSelectTxtSource.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Intent intent = new Intent(MainActivity.this, FilePickerActivity.class);
					intent.putExtra(FilePickerActivity.EXTRA_MODE, FilePickerActivity.MODE_SELECT_PAK);
					startActivityForResult(intent, REQ_SELECT_TXT_SOURCE);
				}
			});

        btnSelectBinOutDir.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Intent intent = new Intent(MainActivity.this, FilePickerActivity.class);
					intent.putExtra(FilePickerActivity.EXTRA_MODE, FilePickerActivity.MODE_SELECT_DIR);
					startActivityForResult(intent, REQ_SELECT_BIN_OUT_DIR);
				}
			});

        btnConvert.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					startConversionProcess();
				}
			});
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;

        String path = data.getStringExtra(FilePickerActivity.EXTRA_RESULT_PATH);

        if (requestCode == REQ_SELECT_BIN_SOURCE) {
            selectedBinSourcePath = path;
            tvSelectedBinSource.setText(path);
            resetOppositeSection(2);
        } else if (requestCode == REQ_SELECT_TXT_OUT_DIR) {
            selectedTxtOutDirPath = path;
            tvSelectedTxtOutDir.setText(path);
            resetOppositeSection(2);
        } else if (requestCode == REQ_SELECT_TXT_SOURCE) {
            selectedTxtSourcePath = path;
            tvSelectedTxtSource.setText(path);
            resetOppositeSection(1);
        } else if (requestCode == REQ_SELECT_BIN_OUT_DIR) {
            selectedBinOutDirPath = path;
            tvSelectedBinOutDir.setText(path);
            resetOppositeSection(1);
        }
        validateInputs();
    }

    // Сброс полей другой секции во избежание двусмысленности при запуске
    private void resetOppositeSection(int sectionToReset) {
        if (sectionToReset == 1) {
            selectedBinSourcePath = "";
            selectedTxtOutDirPath = "";
            tvSelectedBinSource.setText("Файл не выбран");
            tvSelectedTxtOutDir.setText("Папка не выбрана");
            conversionMode = 2;
        } else if (sectionToReset == 2) {
            selectedTxtSourcePath = "";
            selectedBinOutDirPath = "";
            tvSelectedTxtSource.setText("Файл не выбран");
            tvSelectedBinOutDir.setText("Папка не выбрана");
            conversionMode = 1;
        }
    }

    private void validateInputs() {
        boolean canConvert = false;
        if (conversionMode == 1) {
            canConvert = !selectedBinSourcePath.equals("") && !selectedTxtOutDirPath.equals("");
        } else if (conversionMode == 2) {
            canConvert = !selectedTxtSourcePath.equals("") && !selectedBinOutDirPath.equals("");
        }
        btnConvert.setEnabled(canConvert);
    }
    private void setupUiHandler() {
        uiHandler = new Handler() {
            @Override
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case 1: // Обновление лога в консоли
                        String log = (String) msg.obj;
                        tvConsoleLog.append("\n" + log);
                        break;
                    case 2: // Обновление прогресс-бара
                        progressBar.setProgress(msg.arg1);
                        tvStatus.setText((String) msg.obj);
                        break;
                    case 3: // Завершение операции
                        layoutProgress.setVisibility(View.GONE);
                        btnConvert.setEnabled(true);
                        if (msg.arg1 == 1) {
                            Toast.makeText(MainActivity.this, "Успешно завершено!", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(MainActivity.this, "Ошибка: " + msg.obj, Toast.LENGTH_LONG).show();
                        }
                        break;
                }
            }
        };
    }

    private void startConversionProcess() {
        layoutProgress.setVisibility(View.VISIBLE);
        btnConvert.setEnabled(false);
        progressBar.setProgress(0);

        if (conversionMode == 1) {
            tvConsoleLog.setText("Запуск конвертации BIN -> TXT...");
            new Thread(new Runnable() {
					@Override
					public void run() {
						try {
							File source = new File(selectedBinSourcePath);
							File outDir = new File(selectedTxtOutDirPath);
							String outName = source.getName() + ".txt";
							File target = new File(outDir, outName);

							bin2hex.convert(source, target, uiHandler);
						} catch (Exception e) {
							uiHandler.sendMessage(uiHandler.obtainMessage(3, 0, 0, e.getMessage()));
						}
					}
				}).start();
        } else if (conversionMode == 2) {
            tvConsoleLog.setText("Запуск конвертации TXT -> BIN...");
            new Thread(new Runnable() {
					@Override
					public void run() {
						try {
							File source = new File(selectedTxtSourcePath);
							File outDir = new File(selectedBinOutDirPath);
							String outName = source.getName().replaceAll("(?i)\\.txt$", "") + ".bin";
							File target = new File(outDir, outName);

							hex2bin.convert(source, target, uiHandler);
						} catch (Exception e) {
							uiHandler.sendMessage(uiHandler.obtainMessage(3, 0, 0, e.getMessage()));
						}
					}
				}).start();
        }
    }
}

