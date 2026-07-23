package com.gametools.bintools;

import android.os.Handler;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;

public class hex2bin {

    /**
     * Основной метод конвертации текстового HEX в бинарный файл
     *
     * @param source Файл источника (.txt)
     * @param target Файл назначения (.bin)
     * @param handler Хэндлер для отправки логов и прогресса в UI
     * @throws Exception Ошибки чтения/записи
     */
    public static void convert(File source, File target, Handler handler) throws Exception {
        if (!source.exists()) {
            throw new IOException("Исходный текстовый файл не найден!");
        }

        // Ограничение в 3 МБ для исходного TXT (так как 1 МБ бинарника весит ~3 МБ в HEX)
		// Оргинал 3145728
        long totalLength = source.length();
        if (totalLength >  3145728) {
            throw new IOException("Текстовый файл слишком большой !");
        }

        BufferedReader reader = null;
        FileOutputStream fos = null;

        try {
            reader = new BufferedReader(new FileReader(source));
            fos = new FileOutputStream(target);

            sendTargetLog(handler, "Чтение текстовых данных...");

            StringBuilder sb = new StringBuilder();
            String line;
            long bytesReadTotal = 0;

            // Считываем весь текст линии за линией
            while ((line = reader.readLine()) != null) {
                sb.append(line).append(" ");
                bytesReadTotal += line.length();

                // Рассчитываем примерный прогресс чтения
                int progress = (int) ((bytesReadTotal * 50) / totalLength);
                sendTargetProgress(handler, progress, "Чтение: " + progress + "%");
            }

            // Очищаем строку от префиксов 0x, запятых, пробелов и спецсимволов
            sendTargetLog(handler, "Очистка и нормализация HEX-строки...");
            String cleanInput = sb.toString()
				.replaceAll("(?i)0x", " ")
				.replaceAll("[,\\s\\r\\n\\t]+", " ")
				.trim();

            if (cleanInput.length() == 0) {
                throw new IOException("Файл пуст или не содержит валидных данных!");
            }

            // Разделяем строку на отдельные HEX-байты
            String[] hexTokens = cleanInput.split(" ");
            int totalBytes = hexTokens.length;

            sendTargetLog(handler, "Запись бинарных данных: " + totalBytes + " байт...");

            // Записываем каждый токен в бинарный файл
            for (int i = 0; i < totalBytes; i++) {
                String token = hexTokens[i];

                // Проверяем длину токена (должно быть ровно 2 символа для байта)
                if (token.length() != 2) {
                    // Если токен нечетный (например "A"), дополняем нулем слева -> "0A"
                    if (token.length() == 1) {
                        token = "0" + token;
                    } else {
                        throw new IOException("Обнаружен некорректный HEX-байт: '" + token + "' на позиции " + i);
                    }
                }

                // Конвертируем строку в байт и пишем в поток
                int byteVal = Integer.parseInt(token, 16);
                fos.write(byteVal);

                // Обновляем прогресс от 50% до 100%
                if (i % 100 == 0 || i == totalBytes - 1) {
                    int progress = 50 + (int) (((long) i * 50) / totalBytes);
                    sendTargetProgress(handler, progress, "Запись бинарного файла... " + (i + 1) + "/" + totalBytes);
                }
            }

            sendTargetLog(handler, "Успешно записано в: " + target.getName());
            handler.sendMessage(handler.obtainMessage(3, 1, 0, null)); // Успех

        } catch (NumberFormatException e) {
            sendTargetLog(handler, "Ошибка парсинга HEX: Недопустимый символ в файле.");
            throw new IOException("Ошибка структуры HEX! Убедитесь, что файл содержит только шестнадцатеричные символы.");
        } catch (Exception e) {
            handler.sendMessage(handler.obtainMessage(3, 0, 0, e.getMessage())); // Ошибка
            throw e;
        } finally {
            try {
                if (reader != null) reader.close();
                if (fos != null) fos.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private static void sendTargetLog(Handler handler, String message) {
        handler.sendMessage(handler.obtainMessage(1, message));
    }

    private static void sendTargetProgress(Handler handler, int progress, String status) {
        handler.sendMessage(handler.obtainMessage(2, progress, 0, status));
    }
}

