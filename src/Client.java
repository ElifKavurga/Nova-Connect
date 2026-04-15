import swing.ClientSwing;

import javax.swing.*;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class Client implements ClientSwing.IstemciOlaylari {

    private static final String CONNECT = "CONNECT";
    private static final String MESSAGE = "MESSAGE";
    private static final String PRIVATE = "PRIVATE";
    private static final String USER_LIST = "USER_LIST";
    private static final String DISCONNECT = "DISCONNECT";
    private static final String LOG = "LOG";
    private static final String FILE_ALINDI = "FILE_ALINDI";
    private static final String FILE_ALINDI_OZEL = "FILE_ALINDI_OZEL";
    private static final String TXT_ICERIK = "TXT_ICERIK";
    private static final String REGISTER_FILE_PORT = "REGISTER_FILE_PORT";

    private Socket soket;
    private PrintWriter yazar;
    private volatile boolean bagliMi = false;
    private volatile boolean baglaniyorMu = false;

    private String kullaniciAdi;
    private String sunucuIp;
    private int sunucuPort;

    private ServerSocket dosyaAlimSunucusu;
    private volatile boolean dosyaAlimAcik = false;
    private int dosyaAlimPort = -1;

    private final ClientSwing ui;

    public Client(ClientSwing ui) {
        this.ui = ui;
    }

    @Override
    public synchronized void baglan(String ip, int port, String kullaniciAdi) {
        if (bagliMi || baglaniyorMu) {
            return;
        }

        this.kullaniciAdi = kullaniciAdi;
        this.sunucuIp = ip;
        this.sunucuPort = port;

        try {
            dosyaAlimSunucusunuBaslat();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(ui,
                    "Dosya alim portu acilamadi:\n" + e.getMessage(),
                    "Baglanti Hatasi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        baglaniyorMu = true;
        Thread t = new Thread(new BaglantiThread(ip, port, kullaniciAdi), "DinleyiciThread");
        t.start();
    }

    @Override
    public synchronized void baglantiKes() {
        baglaniyorMu = false;
        boolean dahaOnceBagli = bagliMi;
        bagliMi = false;

        if (yazar != null && kullaniciAdi != null) {
            yazar.println(DISCONNECT + "|" + kullaniciAdi);
        }

        try {
            if (soket != null) {
                soket.close();
            }
        } catch (IOException ignored) {
        }

        dosyaAlimSunucusunuKapat();

        if (dahaOnceBagli) {
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    ui.altDurumGuncelle("Baglanti kapatildi.");
                }
            });
        }
    }

    @Override
    public void mesajGonder(String metin) {
        if (!bagliMi || metin == null || metin.isBlank()) {
            return;
        }

        if (metin.startsWith("@")) {
            int bosluk = metin.indexOf(' ');
            if (bosluk > 1) {
                String alici = metin.substring(1, bosluk).trim();
                String icerik = metin.substring(bosluk + 1).trim();
                if (!icerik.isEmpty()) {
                    yazar.println(PRIVATE + "|" + kullaniciAdi + "|" + alici + "|" + icerik);
                }
            } else {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.altDurumGuncelle("Kullanim: @kullaniciAdi mesaj");
                    }
                });
            }
        } else {
            yazar.println(MESSAGE + "|" + kullaniciAdi + "|" + metin);
        }
    }

    @Override
    public void dosyaGonder(String dosyaYolu, String alici) {
        if (!bagliMi || dosyaYolu == null || dosyaYolu.isBlank()) {
            return;
        }

        Thread t = new Thread(new DosyaGonderThread(dosyaYolu, alici), "DosyaGonderThread");
        t.start();
    }

    private synchronized void dosyaAlimSunucusunuBaslat() throws IOException {
        dosyaAlimSunucusu = new ServerSocket(0);
        dosyaAlimPort = dosyaAlimSunucusu.getLocalPort();
        dosyaAlimAcik = true;

        Thread t = new Thread(new DosyaAlimDinleyici(), "DosyaAlimDinleyici");
        t.setDaemon(true);
        t.start();
    }

    private synchronized void dosyaAlimSunucusunuKapat() {
        dosyaAlimAcik = false;
        dosyaAlimPort = -1;
        try {
            if (dosyaAlimSunucusu != null) {
                dosyaAlimSunucusu.close();
            }
        } catch (IOException ignored) {
        } finally {
            dosyaAlimSunucusu = null;
        }
    }

    private class BaglantiThread implements Runnable {
        private final String ip;
        private final int port;
        private final String kullaniciAdi;

        BaglantiThread(String ip, int port, String kullaniciAdi) {
            this.ip = ip;
            this.port = port;
            this.kullaniciAdi = kullaniciAdi;
        }

        @Override
        public void run() {
            try {
                soket = new Socket();
                soket.connect(new InetSocketAddress(ip, port), 5000);

                yazar = new PrintWriter(
                        new OutputStreamWriter(soket.getOutputStream(), StandardCharsets.UTF_8), true);
                BufferedReader okuyucu = new BufferedReader(
                        new InputStreamReader(soket.getInputStream(), StandardCharsets.UTF_8));

                bagliMi = true;
                baglaniyorMu = false;

                yazar.println(CONNECT + "|" + kullaniciAdi);
                yazar.println(REGISTER_FILE_PORT + "|" + dosyaAlimPort);

                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.durumuGuncelle(true, kullaniciAdi, ip, port);
                        ui.logEkle("[BAGLAN]", ip + ":" + port + " baglantisi kuruldu.", "basari");
                        ui.sohbeteMesajEkle("Hos geldiniz, " + kullaniciAdi + "!", "sistem_mesaj");
                        ui.altDurumGuncelle("Baglanti aktif. Dosya alim portu: " + dosyaAlimPort);
                    }
                });

                String satir;
                while ((satir = okuyucu.readLine()) != null) {
                    gelenMesajiIsle(satir);
                }
            } catch (IOException e) {
                final String hata = e.getMessage();
                final boolean hicBaglanamadi = !bagliMi;
                baglaniyorMu = false;

                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        if (hicBaglanamadi) {
                            ui.baglantiBasarisiz("Sunucuya baglanilamadi:\n" + hata);
                        }
                        ui.logEkle("[KOPTU]", "Baglanti kesildi: " + hata, "tehlike");
                    }
                });
            } finally {
                bagliMi = false;
                baglaniyorMu = false;
                dosyaAlimSunucusunuKapat();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.durumuGuncelle(false, kullaniciAdi, ip, port);
                    }
                });
            }
        }
    }

    private class DosyaGonderThread implements Runnable {
        private final String dosyaYolu;
        private final String alici;

        DosyaGonderThread(String dosyaYolu, String alici) {
            this.dosyaYolu = dosyaYolu;
            if (alici == null) {
                this.alici = "";
            } else {
                this.alici = alici.trim();
            }
        }

        @Override
        public void run() {
            try {
                File dosya = new File(dosyaYolu);
                byte[] veri = Files.readAllBytes(dosya.toPath());

                try (Socket dosyaSoket = new Socket(sunucuIp, sunucuPort + 1);
                     DataOutputStream dos = new DataOutputStream(dosyaSoket.getOutputStream())) {

                    dos.writeUTF(kullaniciAdi);
                    dos.writeUTF(alici);
                    dos.writeUTF(dosya.getName());
                    dos.writeLong(veri.length);
                    dos.write(veri);
                    dos.flush();
                }

                final String hedef;
                if (alici.isEmpty()) {
                    hedef = "Herkese";
                } else {
                    hedef = alici;
                }
                final String ad = dosya.getName();
                final int boyut = veri.length;
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.sohbeteMesajEkle("Dosya gonderildi -> " + hedef + ": " + ad + " (" + boyut + " byte)",
                                "dosya_mesaj");
                        ui.logEkle("[DOSYA]", ad + " sunucuya yuklendi -> " + hedef, "basari");
                        ui.altDurumGuncelle("Dosya yuklendi, alicilara yonlendirme bekleniyor.");
                    }
                });
            } catch (IOException e) {
                final String hata = e.getMessage();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.logEkle("[HATA]", "Dosya gonderilemedi: " + hata, "tehlike");
                    }
                });
            }
        }
    }

    private class DosyaAlimDinleyici implements Runnable {
        @Override
        public void run() {
            while (dosyaAlimAcik) {
                try {
                    final Socket gelen = dosyaAlimSunucusu.accept();
                    Thread t = new Thread(new Runnable() {
                        @Override
                        public void run() {
                            gelenDosyayiKaydet(gelen);
                        }
                    }, "DosyaKaydetThread");
                    t.start();
                } catch (IOException e) {
                    if (dosyaAlimAcik) {
                        final String hata = e.getMessage();
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                ui.logEkle("[HATA]", "Dosya alim dinleyicisi durdu: " + hata, "tehlike");
                            }
                        });
                    }
                    return;
                }
            }
        }
    }

    private void gelenDosyayiKaydet(Socket gelen) {
        try (Socket soket = gelen;
             DataInputStream dis = new DataInputStream(soket.getInputStream())) {

            String gonderen = dis.readUTF();
            String dosyaAdi = dis.readUTF();
            long boyut = dis.readLong();
            boolean ozelMi = dis.readBoolean();

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] tampon = new byte[8192];
            long alinan = 0;

            while (alinan < boyut) {
                int okunan = dis.read(tampon, 0, (int) Math.min(tampon.length, boyut - alinan));
                if (okunan == -1) {
                    break;
                }
                buffer.write(tampon, 0, okunan);
                alinan += okunan;
            }

            if (alinan != boyut) {
                throw new IOException("Eksik dosya verisi. Beklenen=" + boyut + ", alinan=" + alinan);
            }

            Path hedef = dosyaKayitYeriSor(dosyaAdi, gonderen);
            if (hedef == null) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.sohbeteMesajEkle("Dosya kaydi iptal edildi: " + dosyaAdi, "sistem_mesaj");
                        ui.logEkle("[INDIR]", dosyaAdi + " kaydi iptal edildi.", "bilgi");
                    }
                });
                return;
            }
            Files.write(hedef, buffer.toByteArray(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            final String mesaj;
            if (ozelMi) {
                mesaj = "[Ozel] Dosya basariyla indirildi: " + hedef.getFileName() + " <- " + gonderen;
            } else {
                mesaj = "Dosya basariyla indirildi: " + hedef.getFileName() + " <- " + gonderen;
            }
            final String hedefYolu = hedef.toString();

            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    ui.sohbeteMesajEkle(mesaj, "dosya_mesaj");
                    ui.logEkle("[INDIR]", hedefYolu, "basari");
                    ui.altDurumGuncelle("Dosya kaydedildi: " + hedefYolu);
                }
            });
        } catch (IOException e) {
            final String hata = e.getMessage();
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    ui.sohbeteMesajEkle("Dosya indirilemedi: " + hata, "balon_diger");
                    ui.logEkle("[HATA]", "Dosya kaydi basarisiz: " + hata, "tehlike");
                }
            });
        }
    }

    private Path dosyaKayitYeriSor(String dosyaAdi, String gonderen) throws IOException {
        AtomicReference<Path> secilenYol = new AtomicReference<>();
        AtomicReference<RuntimeException> hata = new AtomicReference<>();

        Runnable diyalog = new Runnable() {
            @Override
            public void run() {
            JFileChooser secici = new JFileChooser();
            secici.setDialogTitle("Kaydet: " + dosyaAdi + " <- " + gonderen);
            secici.setSelectedFile(new File(dosyaAdi));

            int sonuc = secici.showSaveDialog(ui);
            if (sonuc != JFileChooser.APPROVE_OPTION) {
                return;
            }

            File secilenDosya = secici.getSelectedFile();
            if (secilenDosya.exists()) {
                int ustuneYaz = JOptionPane.showConfirmDialog(
                        ui,
                        "Dosya zaten var. Uzerine yazilsin mi?",
                        "Dosya Var",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (ustuneYaz != JOptionPane.YES_OPTION) {
                    return;
                }
            }

            try {
                Path ebeveyn = secilenDosya.toPath().toAbsolutePath().getParent();
                if (ebeveyn != null) {
                    Files.createDirectories(ebeveyn);
                }
                secilenYol.set(secilenDosya.toPath().toAbsolutePath());
            } catch (IOException e) {
                hata.set(new RuntimeException(e));
            }
            }
        };

        try {
            if (SwingUtilities.isEventDispatchThread()) {
                diyalog.run();
            } else {
                SwingUtilities.invokeAndWait(diyalog);
            }
        } catch (Exception e) {
            throw new IOException("Kaydetme diyalo gu acilamadi: " + e.getMessage(), e);
        }

        if (hata.get() != null) {
            throw new IOException("Secilen klasor hazirlanamadi: " + hata.get().getCause().getMessage(), hata.get());
        }

        return secilenYol.get();
    }
    private void gelenMesajiIsle(String satir) {
        String[] p = satir.split("\\|", -1);
        String komut = p[0];

        if (MESSAGE.equals(komut)) {
            if (p.length >= 3) {
                boolean benim = p[1].equals(kullaniciAdi);
                String stil;
                if (benim) {
                    stil = "balon_kendim";
                } else {
                    stil = "balon_diger";
                }
                String goster = p[1] + ": " + p[2];
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.sohbeteMesajEkle(goster, stil);
                    }
                });
            }
        } else if (PRIVATE.equals(komut)) {
            if (p.length >= 4) {
                boolean benim = p[1].equals(kullaniciAdi);
                String goruntu;
                if (benim) {
                    goruntu = "[Ozel -> " + p[2] + "] " + p[3];
                } else {
                    goruntu = "[Ozel <- " + p[1] + "] " + p[3];
                }
                String stil;
                if (benim) {
                    stil = "balon_kendim";
                } else {
                    stil = "balon_diger";
                }
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.sohbeteMesajEkle(goruntu, stil);
                    }
                });
            }
        } else if (USER_LIST.equals(komut)) {
            if (p.length >= 2 && !p[1].isBlank()) {
                final List<String> adlar = Arrays.asList(p[1].split(","));
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.cevrimiciListesiniGuncelle(adlar);
                    }
                });
            } else {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.cevrimiciListesiniGuncelle(Collections.<String>emptyList());
                    }
                });
            }
        } else if (LOG.equals(komut)) {
            if (p.length >= 2) {
                final String bilgi = p[1];
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.logEkle("[SUNUCU]", bilgi, "bilgi");
                        ui.sohbeteMesajEkle("Bilgi: " + bilgi, "sistem_mesaj");
                    }
                });
            }
        } else if (FILE_ALINDI.equals(komut)) {
            if (p.length >= 5) {
                boolean basarili = Boolean.parseBoolean(p[4]);
                final String mesaj;
                if (basarili) {
                    mesaj = "Sunucu dosyayi alicilara yonlendirdi: " + p[2] + " (" + p[3] + " byte)";
                } else {
                    mesaj = "Sunucu dosyayi aldi ancak aktif aliciya iletemedi: " + p[2];
                }
                final String stil;
                if (basarili) {
                    stil = "dosya_mesaj";
                } else {
                    stil = "balon_diger";
                }
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.sohbeteMesajEkle(mesaj, stil);
                    }
                });
            }
        } else if (FILE_ALINDI_OZEL.equals(komut)) {
            if (p.length >= 6) {
                boolean basarili = Boolean.parseBoolean(p[5]);
                boolean benim = p[1].equals(kullaniciAdi);
                String yon;
                if (benim) {
                    yon = "-> " + p[2];
                } else {
                    yon = "<- " + p[1];
                }
                final String mesaj;
                if (basarili) {
                    mesaj = "[Ozel] Dosya yonlendirildi " + yon + ": " + p[3] + " (" + p[4] + " byte)";
                } else {
                    mesaj = "[Ozel] Dosya iletilemedi " + p[1] + " -> " + p[2] + ": " + p[3];
                }
                final String stil;
                if (basarili) {
                    stil = "dosya_mesaj";
                } else {
                    stil = "balon_diger";
                }
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.sohbeteMesajEkle(mesaj, stil);
                    }
                });
            }
        } else if (TXT_ICERIK.equals(komut)) {
            String[] tp = satir.split("\\|", 4);
            if (tp.length >= 4) {
                final String gonderen = tp[1];
                final String dosyaAdi = tp[2];
                final String icerik = tp[3];
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.sohbeteMesajEkle("TXT onizleme aciliyor: " + dosyaAdi + " <- " + gonderen, "dosya_mesaj");
                        JTextArea alan = new JTextArea(icerik);
                        alan.setEditable(false);
                        alan.setRows(20);
                        alan.setColumns(60);
                        alan.setLineWrap(true);
                        alan.setWrapStyleWord(true);
                        alan.setFont(new java.awt.Font("Consolas", java.awt.Font.PLAIN, 13));
                        JScrollPane scroll = new JScrollPane(alan);
                        JOptionPane.showMessageDialog(ui, scroll,
                                dosyaAdi + " - " + gonderen,
                                JOptionPane.INFORMATION_MESSAGE);
                    }
                });
            }
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                ClientSwing ui = new ClientSwing();
                Client istemci = new Client(ui);
                ui.setIstemci(istemci);
                ui.setVisible(true);
            }
        });
    }
}
