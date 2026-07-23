package com.gametools.bintools;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class FilePickerActivity extends Activity {
    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_RESULT_PATH = "result_path";

    public static final int MODE_SELECT_PAK = 1; // Выбор конкретного файла
    public static final int MODE_SELECT_DIR = 2; // Выбор папки для сохранения

    private int currentMode = MODE_SELECT_PAK;
    private File currentDir;
    private List<File> filesList = new ArrayList<File>();

    private TextView tvCurrentPath;
    private ListView listView;
    private Button btnConfirmSelection;
    private Button btnCancel;
    private FileListAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_file_picker);

        currentMode = getIntent().getIntExtra(EXTRA_MODE, MODE_SELECT_PAK);

        tvCurrentPath = (TextView) findViewById(R.id.tvCurrentPath);
        listView = (ListView) findViewById(R.id.listView);
        btnConfirmSelection = (Button) findViewById(R.id.btnConfirmSelection);
        btnCancel = (Button) findViewById(R.id.btnCancel);

        if (currentMode == MODE_SELECT_PAK) {
            btnConfirmSelection.setVisibility(View.GONE); // При выборе файла кнопка "Выбрать папку" не нужна
        } else if (currentMode == MODE_SELECT_DIR) {
            btnConfirmSelection.setText("Выбрать эту папку");
        }

        String state = Environment.getExternalStorageState();
        if (Environment.MEDIA_MOUNTED.equals(state) || Environment.MEDIA_MOUNTED_READ_ONLY.equals(state)) {
            currentDir = Environment.getExternalStorageDirectory();
        } else {
            currentDir = new File("/");
        }

        adapter = new FileListAdapter();
        listView.setAdapter(adapter);

        btnConfirmSelection.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (currentMode == MODE_SELECT_DIR) {
						returnSingleResult(currentDir.getAbsolutePath());
					}
				}
			});

        btnCancel.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					setResult(RESULT_CANCELED);
					finish();
				}
			});

        refreshFilesList();
    }
    private void refreshFilesList() {
        tvCurrentPath.setText("Путь: " + currentDir.getAbsolutePath());
        filesList.clear();

        File[] files = currentDir.listFiles();
        List<File> dirs = new ArrayList<File>();
        List<File> fls = new ArrayList<File>();

        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    dirs.add(file);
                } else {
                    fls.add(file);
                }
            }
        }

        // Сортировка по алфавиту без учета регистра для Java 1.5/1.6 (Android 2.3)
        Comparator<File> alphabetComparator = new Comparator<File>() {
            @Override
            public int compare(File f1, File f2) {
                return f1.getName().toLowerCase().compareTo(f2.getName().toLowerCase());
            }
        };

        Collections.sort(dirs, alphabetComparator);
        Collections.sort(fls, alphabetComparator);

        // Добавляем переход на уровень вверх, если родитель существует
        if (currentDir.getParentFile() != null) {
            filesList.add(new File(currentDir, ".."));
        }

        filesList.addAll(dirs);
        filesList.addAll(fls);

        adapter.notifyDataSetChanged();
        listView.setSelection(0);
    }

    private void returnSingleResult(String path) {
        Intent intent = new Intent();
        intent.putExtra(EXTRA_RESULT_PATH, path);
        setResult(RESULT_OK, intent);
        finish();
    }

    @Override
    public void onBackPressed() {
        if (currentDir.getParentFile() != null) {
            currentDir = currentDir.getParentFile();
            refreshFilesList();
        } else {
            super.onBackPressed();
        }
    }

    // Кастомный адаптер для отображения папок и файлов
    private class FileListAdapter extends BaseAdapter {
        @Override
        public int getCount() { return filesList.size(); }
        @Override
        public Object getItem(int pos) { return filesList.get(pos); }
        @Override
        public long getItemId(int pos) { return pos; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view = convertView;
            if (view == null) {
                LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
                view = inflater.inflate(R.layout.item_file, parent, false);
            }

            View layoutSelectZone = view.findViewById(R.id.layoutSelectZone);
            View layoutContentZone = view.findViewById(R.id.layoutContentZone);
            TextView tvName = (TextView) view.findViewById(R.id.tvFileName);
            CheckBox cbSelect = (CheckBox) view.findViewById(R.id.cbSelect);

            final File file = filesList.get(position);

            // Обработка кнопки возврата назад
            if (file.getName().equals("..")) {
                tvName.setText(".. [Вверх]");
                cbSelect.setVisibility(View.GONE);
                layoutSelectZone.setClickable(false);
            } else {
                tvName.setText(file.getName());
                cbSelect.setVisibility(View.GONE); // Множественный выбор убран под вашу текущую задачу
                layoutSelectZone.setClickable(false);
            }

            // Обработка клика по правой (основной) зоне элемента списка
            layoutContentZone.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						if (file.getName().equals("..")) {
							if (currentDir.getParentFile() != null) {
								currentDir = currentDir.getParentFile();
								refreshFilesList();
							}
							return;
						}

						if (file.isDirectory()) {
							currentDir = file;
							refreshFilesList();
						} else {
							// Если активен режим выбора файла, возвращаем результат
							if (currentMode == MODE_SELECT_PAK) {
								returnSingleResult(file.getAbsolutePath());
							}
						}
					}
				});

            return view;
        }
    }
}

