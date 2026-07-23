package com.gametools.bintools;

import android.os.Handler;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public class bin2hex {

    /**
     * Основной метод конвертации бинарного файла в текстовый HEX
     *
     * @param source Файл источника (.bin, .3d и т.д.)
     * @param target Файл назначения (.txt)
     * @param handler Хэндлер для отправки логов и прогресса в UI
     * @throws Exception Ошибки чтения/записи
     */
    public static void convert(File source, File target, Handler handler) throws Exception {
        if (!source.exists()) {
            throw new IOException("Исходный бинарный файл не найден!");
        }

        long totalBytes = source.length();
        // Жесткое ограничение в 1 МБ (1,048,576 байт), как требовалось в ТЗ
		// Оргинал 1048576
        if (totalBytes > 1048576) {
            throw new IOException("Файл превышает допустимый размер !");
        }

        if (totalBytes == 0) {
            throw new IOException("Выбранный файл пуст (0 байт)!");
        }

        FileInputStream fis = null;
        FileOutputStream fos = null;

        try {
            fis = new FileInputStream(source);
            fos = new FileOutputStream(target);

            sendTargetLog(handler, "Запуск побайтового чтения файла: " + source.getName());
            sendTargetLog(handler, "Размер файла: " + totalBytes + " байт.");

            // Размер буфера чтения — 4 КБ. Оптимально для скорости и памяти на старых Android
            byte[] buffer = new byte[4096];
            long bytesProcessed = 0;
            int bytesRead;

            // Таблица для ускоренной конвертации байт -> HEX без вызова тяжелого String.format в цикле
            char[] hexDigits = "0123456789ABCDEF".toCharArray();

            while ((bytesRead = fis.read(buffer)) != -1) {
                // Каждый байт превращается в 3 символа: 2 знака HEX + 1 пробел
                // Для буфера в 4096 байт размер текстового блока будет 12288 символов
                StringBuilder sb = new StringBuilder(bytesRead * 3);

                for (int i = 0; i < bytesRead; i++) {
                    int v = buffer[i] & 0xFF;
                    sb.append(hexDigits[v >>> 4]);
                    sb.append(hexDigits[v & 0x0F]);
                    sb.append(' '); // Разделитель байт
                }

                // Записываем текстовый блок в файл в кодировке UTF-8
                fos.write(sb.toString().getBytes("UTF-8"));

                bytesProcessed += bytesRead;

                // Расчет прогресса от 0 до 100%
                int progress = (int) ((bytesProcessed * 100) / totalBytes);
                sendTargetProgress(handler, progress, "Обработано: " + bytesProcessed + " / " + totalBytes + " байт");
            }

            sendTargetLog(handler, "Конвертация успешно завершена!");
            sendTargetLog(handler, "Результат сохранен в: " + target.getName());

            // Отправляем финальный сигнал успеха (1 - успех) в MainActivity
            handler.sendMessage(handler.obtainMessage(3, 1, 0, null));

        } catch (Exception e) {
            // Отправляем сигнал об ошибке (0 - ошибка) в MainActivity
            handler.sendMessage(handler.obtainMessage(3, 0, 0, e.getMessage()));
            throw e;
        } finally {
            try {
                if (fis != null) fis.close();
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

