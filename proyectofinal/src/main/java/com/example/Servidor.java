package com.example;

import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

public class Servidor extends Thread {
    protected ServerSocket serverSocket;
    protected int port = 12345;

    public Servidor() throws IOException {
        serverSocket = new ServerSocket(this.port);
    }

    @Override
    public void run() {
        System.out.println("Servidor escuchando en puerto " + port);
        while (true) {
            try {
                Socket server = serverSocket.accept();
                DataInputStream in = new DataInputStream(server.getInputStream());
                DataOutputStream out = new DataOutputStream(server.getOutputStream());

                String meta = in.readUTF();
                String[] parts = meta.split("\\|");
                String tipo = parts[0];
                String nombreOriginal = parts[1];

                System.out.println("Recibiendo: " + tipo + " (" + nombreOriginal + ")");

                if (tipo.equals("HUFFMAN")) {
                    // ... (Tu código Huffman con Reflection sigue igual) ...
                    // Resumen:
                    Map<Character, Integer> freqs = new HashMap<>();
                    if(in.readUTF().equals("FREQ_START")) {
                        int c = in.readInt();
                        for(int i=0; i<c; i++) freqs.put(in.readChar(), in.readInt());
                    }
                    String recFile = "received_" + nombreOriginal.replace(".txt", ".bin");
                    recibirBase64(in, recFile);
                    
                    HuffmanCoding h = new HuffmanCoding(recFile);
                    Method mkHeap = HuffmanCoding.class.getDeclaredMethod("make_heap", Map.class); mkHeap.setAccessible(true);
                    Method mrgNodes = HuffmanCoding.class.getDeclaredMethod("merge_nodes"); mrgNodes.setAccessible(true);
                    Method mkCodes = HuffmanCoding.class.getDeclaredMethod("make_codes"); mkCodes.setAccessible(true);
                    mkHeap.invoke(h, freqs); mrgNodes.invoke(h); mkCodes.invoke(h);
                    
                    String finalP = h.decompress(recFile);
                    System.out.println("Huffman recuperado: " + finalP);

                } else if (tipo.equals("KMEANS")) {
                     // ... (Tu código KMeans sigue igual) ...
                    String recFile = "received_" + nombreOriginal + ".png";
                    recibirBase64(in, recFile);
                    System.out.println("KMeans recibido: " + recFile);

                } else if (tipo.equals("RICE")) {
                    String receivedFile = "received_bits_" + nombreOriginal + ".txt";
                    String finalFileName = "decompressed_" + nombreOriginal;
                    
                    PrintWriter pw = new PrintWriter(new FileWriter(receivedFile));
                    BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(finalFileName));
                    
                    String line;
                    int M = 8;
                    while (!(line = in.readUTF()).equals("END")) {
                        pw.println(line);
                        int val = RiceCoder.riceDecoder(line, M);
                        bos.write(val);
                    }
                    pw.close();
                    bos.close(); // Importante cerrar antes de reproducir
                    
                    System.out.println("Rice recuperado en: " + finalFileName);
                    
                    // --- REPRODUCIR DESPUÉS DE DESCOMPRIMIR ---
                    reproducirAudio(finalFileName);
                    // ------------------------------------------
                }

                out.writeUTF("Proceso completado.");
                server.close();

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void recibirBase64(DataInputStream in, String outPath) throws IOException {
        FileOutputStream fos = new FileOutputStream(outPath);
        String line;
        while (!(line = in.readUTF()).equals("END")) {
            byte[] b = Base64.getDecoder().decode(line);
            fos.write(b);
        }
        fos.close();
    }

    // --- NUEVO MÉTODO PARA REPRODUCIR (Igual que en Cliente) ---
    public void reproducirAudio(String ruta) {
        try {
            File audioFile = new File(ruta);
            if(ruta.toLowerCase().endsWith(".wav")) {
                System.out.println(">>> Reproduciendo audio recuperado: " + audioFile.getName());
                AudioInputStream audioStream = AudioSystem.getAudioInputStream(audioFile);
                Clip clip = AudioSystem.getClip();
                clip.open(audioStream);
                clip.start();
                
                while(clip.getMicrosecondLength() != clip.getMicrosecondPosition()) {
                    Thread.sleep(100);
                }
                clip.close();
                System.out.println(">>> Fin de reproducción.");
            } else {
                System.out.println("(Archivo no es .wav, omitiendo reproducción)");
            }
        } catch (Exception e) {
            System.out.println("Error reproduciendo audio: " + e.getMessage());
        }
    }
}