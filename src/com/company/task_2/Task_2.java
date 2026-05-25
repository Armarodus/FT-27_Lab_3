package com.company.task_2;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Random;

public class Task_2 {
    private static final String PYTHON_PATH = "python3";
    private static final String SCRIPT_PATH = "src/com/company/task_2/sub_process.py";

    public static void main(String[] args) throws Exception {
        System.out.println("--- TASK 2: Передача даних між двома процесами різного роду ---");
        Random rand = new Random();
        File workingDir = new File(System.getProperty("user.dir"));

        // MESSAGE PASSING - Point to Point
        int num1 = rand.nextInt(10000);
        System.out.printf("\n[Java-Send] Ініціалізація передачі числа %d до підпроцесу...\n", num1);

        long startPipe = System.nanoTime();
        ProcessBuilder pbPipe = new ProcessBuilder(PYTHON_PATH, SCRIPT_PATH, "recv");
        pbPipe.directory(workingDir);
        Process procPipe = pbPipe.start();

        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(procPipe.getOutputStream()));
        writer.write(num1 + "\n");
        writer.flush();

        BufferedReader reader = new BufferedReader(new InputStreamReader(procPipe.getInputStream()));
        String pythonOutput = reader.readLine(); // комбінований рядок з Python
        procPipe.waitFor();
        long endPipe = System.nanoTime();

        // розділяємо отримані дані
        if (pythonOutput != null && pythonOutput.contains(", RESPONSE:")) {
            String[] parts = pythonOutput.split(", RESPONSE:");
            System.out.println("[Python-Recv] " + parts[0]);
            System.out.printf("[Java-Recv] Отримано фінальну відповідь: %s (Втрати : %,d нс)\n", parts[1], (endPipe - startPipe));
        }

        // SHARED MEMORY
        int num2 = rand.nextInt(10000);
        System.out.printf("\n[Java-Write] Запис числа %d у сегмент спільної пам'яті...\n", num2);

        long startMmap = System.nanoTime();
        File sharedFile = new File(workingDir, "shared.dat");
        try (RandomAccessFile raf = new RandomAccessFile(sharedFile, "rw");
             FileChannel channel = raf.getChannel()) {

            MappedByteBuffer buffer = channel.map(FileChannel.MapMode.READ_WRITE, 0, 64);
            buffer.clear();
            buffer.put((num2 + "\n").getBytes());

            ProcessBuilder pbMmap = new ProcessBuilder(PYTHON_PATH, SCRIPT_PATH, "mmap");
            pbMmap.directory(workingDir);
            Process procMmap = pbMmap.start();

            // лог Python
            BufferedReader mmapReader = new BufferedReader(new InputStreamReader(procMmap.getInputStream()));
            String pythonMmapLog = mmapReader.readLine();
            procMmap.waitFor();

            buffer.position(0);
            byte[] responseBytes = new byte[32];
            buffer.get(responseBytes);
            String replyMmap = new String(responseBytes).trim();
            long endMmap = System.nanoTime();

            if (pythonMmapLog != null) System.out.println("[Python-Mmap] " + pythonMmapLog);
            System.out.printf("[Java-Mmap-Read] Зчитано стан із пам'яті: %s (Втрати : %,d нс)\n", replyMmap, (endMmap - startMmap));
        } finally {
            if (sharedFile.exists()) sharedFile.delete();
        }

        // MESSAGE PASSING - BCAST
        int num3 = rand.nextInt(10000);
        System.out.printf("\n[Java-Root] Підготовка широкомовного пакета (Bcast) із числом %d...\n", num3);

        long startSocket = System.nanoTime();
        try (ServerSocket serverSocket = new ServerSocket(9999)) {

            ProcessBuilder pbSocket = new ProcessBuilder(PYTHON_PATH, SCRIPT_PATH, "bcast");
            pbSocket.directory(workingDir);
            Process procSocket = pbSocket.start();

            try (Socket socket = serverSocket.accept();
                 PrintWriter sockWriter = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader sockReader = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                sockWriter.println(num3);
                String replySocket = sockReader.readLine();

                // Python log
                BufferedReader socketReader = new BufferedReader(new InputStreamReader(procSocket.getInputStream()));
                String pythonSocketLog = socketReader.readLine();
                procSocket.waitFor();
                long endSocket = System.nanoTime();

                if (pythonSocketLog != null) System.out.println("[Python-Bcast] " + pythonSocketLog);
                System.out.printf("[Java-Root-End] Отримано підтвердження доставки: %s (Втрати : %,d нс)\n", replySocket, (endSocket - startSocket));
            } finally {
                procSocket.destroy();
            }
        }
    }
}