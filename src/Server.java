import swing.ServerSwing;

import javax.swing.*;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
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
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Server implements ServerSwing.SunucuOlaylari {

    static final String CONNECT = "CONNECT";
    static final String MESSAGE = "MESSAGE";
    static final String PRIVATE = "PRIVATE";
    static final String USER_LIST = "USER_LIST";
    static final String DISCONNECT = "DISCONNECT";
    static final String LOG = "LOG";
    static final String FILE_ALINDI = "FILE_ALINDI";
    static final String FILE_ALINDI_OZEL = "FILE_ALINDI_OZEL";
    static final String TXT_ICERIK = "TXT_ICERIK";
    static final String REGISTER_FILE_PORT = "REGISTER_FILE_PORT";

    private final Map<String, ClientBaglantisi> baglilar = new ConcurrentHashMap<>();

    private ServerSocket sunucuSoketi;
    private ServerSocket dosyaSunucuSoketi;
    private volatile boolean calisiyorMu = false;

    private final ServerSwing ui;

    public Server(ServerSwing ui) {
        this.ui = ui;
    }

    @Override
    public synchronized void baslat(int port) {
        if (calisiyorMu) {
            return;
        }

        Thread t = new Thread(new KabulThread(port), "Sunucu-KabulThread");
        t.start();
    }

    @Override
    public synchronized void durdur() {
        if (!calisiyorMu) {
            return;
        }

        calisiyorMu = false;
        herkeseBildir(LOG + "|Sunucu kapatiliyor...", null);

        List<ClientBaglantisi> baglantiKopyasi = new ArrayList<>(baglilar.values());
        baglilar.clear();

        for (ClientBaglantisi baglanti : baglantiKopyasi) {
            try {
                baglanti.socket.close();
            } catch (IOException ignored) {
            }
        }

        try {
            if (sunucuSoketi != null) {
                sunucuSoketi.close();
            }
        } catch (IOException ignored) {
        }

        try {
            if (dosyaSunucuSoketi != null) {
                dosyaSunucuSoketi.close();
            }
        } catch (IOException ignored) {
        }

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                ui.durumuGuncelle(false, 0);
                ui.kullaniciListesiniGuncelle(Collections.<String>emptyList());
                ui.bagliSayisiGuncelle(0);
                ui.logEkle("[DURDUR]", "Sunucu durduruldu.", "tehlike");
                ui.altDurumGuncelle("Sunucu kapali.");
            }
        });
    }

    synchronized void herkeseBildir(String mesaj, String haric) {
        for (Map.Entry<String, ClientBaglantisi> giris : baglilar.entrySet()) {
            if (!giris.getKey().equals(haric)) {
                giris.getValue().writer.println(mesaj);
            }
        }
    }

    synchronized void sadeceBildir(String kullanici1, String kullanici2, String mesaj) {
        ClientBaglantisi ilk = baglilar.get(kullanici1);
        ClientBaglantisi ikinci = baglilar.get(kullanici2);

        if (ilk != null) {
            ilk.writer.println(mesaj);
        }
        if (ikinci != null && !kullanici2.equals(kullanici1)) {
            ikinci.writer.println(mesaj);
        }
    }

    synchronized void tekKisiyeBildir(String kullaniciAdi, String mesaj) {
        ClientBaglantisi baglanti = baglilar.get(kullaniciAdi);
        if (baglanti != null) {
            baglanti.writer.println(mesaj);
        }
    }

    synchronized void listeGuncelle() {
        List<String> adlar = new ArrayList<>(baglilar.keySet());
        adlar.sort(String.CASE_INSENSITIVE_ORDER);

        String liste = String.join(",", adlar);
        herkeseBildir(USER_LIST + "|" + liste, null);

        final int sayi = adlar.size();
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                ui.kullaniciListesiniGuncelle(adlar);
                ui.bagliSayisiGuncelle(sayi);
            }
        });
    }

    private int dosyayiAlicilaraIlet(List<ClientBaglantisi> alicilar, String gonderen, String dosyaAdi,
                                     byte[] veri, boolean ozelMi) {
        int teslimSayisi = 0;
        for (ClientBaglantisi alici : alicilar) {
            if (alici.filePort <= 0) {
                continue;
            }

            try (Socket soket = new Socket()) {
                soket.connect(new InetSocketAddress(alici.host, alici.filePort), 5000);
                DataOutputStream dos = new DataOutputStream(soket.getOutputStream());
                dos.writeUTF(gonderen);
                dos.writeUTF(dosyaAdi);
                dos.writeLong(veri.length);
                dos.writeBoolean(ozelMi);
                dos.write(veri);
                dos.flush();
                teslimSayisi++;
            } catch (IOException e) {
                final String hedef = alici.kullaniciAdi;
                final String hata = e.getMessage();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.logEkle("[HATA]", "Dosya iletimi basarisiz -> " + hedef + ": " + hata, "tehlike");
                    }
                });
            }
        }
        return teslimSayisi;
    }

    private class KabulThread implements Runnable {
        private final int port;

        KabulThread(int port) {
            this.port = port;
        }

        @Override
        public void run() {
            try {
                sunucuSoketi = new ServerSocket(port);
                calisiyorMu = true;

                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.durumuGuncelle(true, port);
                        ui.logEkle("[BASLAT]", port + " portunda dinleniyor.", "basari");
                        ui.altDurumGuncelle("Sunucu hazir. Dosya portu: " + (port + 1));
                    }
                });

                Thread dosyaThread = new Thread(new DosyaAliciSunucu(port + 1), "Dosya-AlimThread");
                dosyaThread.start();

                while (calisiyorMu) {
                    Socket gelenSoket = sunucuSoketi.accept();
                    Thread islemciThread = new Thread(new IstemciIsleyici(gelenSoket), "IstemciIsleyici");
                    islemciThread.start();
                }
            } catch (IOException e) {
                if (calisiyorMu) {
                    final String hata = e.getMessage();
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            ui.logEkle("[HATA]", "Sunucu hatasi: " + hata, "tehlike");
                        }
                    });
                }
            }
        }
    }

    private class IstemciIsleyici implements Runnable {
        private final Socket soket;
        private String kullaniciAdi;
        private ClientBaglantisi baglanti;

        IstemciIsleyici(Socket soket) {
            this.soket = soket;
            final String adres = soket.getInetAddress().getHostAddress();
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    ui.logEkle("[BAGLANTI]", "Yeni baglanti: " + adres, "bilgi");
                }
            });
        }

        @Override
        public void run() {
            try {
                BufferedReader okuyucu = new BufferedReader(
                        new InputStreamReader(soket.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter yazar = new PrintWriter(
                        new OutputStreamWriter(soket.getOutputStream(), StandardCharsets.UTF_8), true);

                String ilkSatir = okuyucu.readLine();
                if (ilkSatir == null || !ilkSatir.startsWith(CONNECT + "|")) {
                    soket.close();
                    return;
                }

                kullaniciAdi = ilkSatir.split("\\|", 2)[1].trim();
                if (kullaniciAdi.isEmpty()) {
                    yazar.println(LOG + "|Kullanici adi bos olamaz.");
                    soket.close();
                    return;
                }

                if (baglilar.containsKey(kullaniciAdi)) {
                    yazar.println(LOG + "|Bu kullanici adi zaten kullaniliyor.");
                    soket.close();
                    return;
                }

                baglanti = new ClientBaglantisi(kullaniciAdi, soket, yazar, soket.getInetAddress().getHostAddress());
                baglilar.put(kullaniciAdi, baglanti);
                listeGuncelle();
                herkeseBildir(MESSAGE + "|Sistem|" + kullaniciAdi + " katildi.", kullaniciAdi);

                final String ad = kullaniciAdi;
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.logEkle("[+]", ad + " baglandi.", "basari");
                    }
                });

                String satir;
                while ((satir = okuyucu.readLine()) != null) {
                    String[] p = satir.split("\\|", -1);
                    String komut = p[0];

                    if (MESSAGE.equals(komut)) {
                        if (p.length >= 3) {
                            herkeseBildir(satir, null);
                            final String mesaj = p[2];
                            SwingUtilities.invokeLater(new Runnable() {
                                @Override
                                public void run() {
                                    ui.logEkle("[MSG]", kullaniciAdi + ": " + mesaj, "bilgi");
                                }
                            });
                        }
                    } else if (PRIVATE.equals(komut)) {
                        if (p.length >= 4) {
                            ClientBaglantisi alici = baglilar.get(p[2]);
                            if (alici != null) {
                                alici.writer.println(satir);
                                yazar.println(satir);
                            } else {
                                yazar.println(LOG + "|'" + p[2] + "' bulunamadi.");
                            }
                            final String hedef = p[2];
                            SwingUtilities.invokeLater(new Runnable() {
                                @Override
                                public void run() {
                                    ui.logEkle("[OZEL]", kullaniciAdi + " -> " + hedef, "bilgi");
                                }
                            });
                        }
                    } else if (REGISTER_FILE_PORT.equals(komut)) {
                        if (p.length >= 2) {
                            try {
                                baglanti.filePort = Integer.parseInt(p[1]);
                                SwingUtilities.invokeLater(new Runnable() {
                                    @Override
                                    public void run() {
                                        ui.logEkle("[DOSYA]", kullaniciAdi + " dosya portu: " + baglanti.filePort, "bilgi");
                                    }
                                });
                            } catch (NumberFormatException ex) {
                                yazar.println(LOG + "|Gecersiz dosya portu bildirildi.");
                            }
                        }
                    } else if (DISCONNECT.equals(komut)) {
                        return;
                    }
                }
            } catch (IOException ignored) {
            } finally {
                if (kullaniciAdi != null && baglanti != null) {
                    baglilar.remove(kullaniciAdi, baglanti);
                    listeGuncelle();
                    herkeseBildir(MESSAGE + "|Sistem|" + kullaniciAdi + " ayrildi.", null);
                    final String ad = kullaniciAdi;
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            ui.logEkle("[-]", ad + " baglantisi kesildi.", "tehlike");
                        }
                    });
                }
                try {
                    soket.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private class DosyaAliciSunucu implements Runnable {
        private final int port;

        DosyaAliciSunucu(int port) {
            this.port = port;
        }

        @Override
        public void run() {
            try {
                dosyaSunucuSoketi = new ServerSocket(port);
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.logEkle("[DOSYA]", "Dosya alim portu: " + port, "bilgi");
                    }
                });

                while (calisiyorMu) {
                    Socket dosyaSoket = dosyaSunucuSoketi.accept();
                    Thread t = new Thread(new DosyaAlimThread(dosyaSoket), "DosyaAlimThread");
                    t.start();
                }
            } catch (IOException e) {
                if (calisiyorMu) {
                    final String hata = e.getMessage();
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            ui.logEkle("[HATA]", "Dosya sunucu hatasi: " + hata, "tehlike");
                        }
                    });
                }
            }
        }
    }

    private class DosyaAlimThread implements Runnable {
        private final Socket soket;

        DosyaAlimThread(Socket soket) {
            this.soket = soket;
        }

        @Override
        public void run() {
            try (Socket dosyaSoketi = soket;
                 DataInputStream dis = new DataInputStream(dosyaSoketi.getInputStream())) {

                String gonderen = dis.readUTF();
                String alici = dis.readUTF();
                String dosyaAdi = dis.readUTF();
                long boyut = dis.readLong();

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

                boolean basarili = alinan == boyut;
                byte[] veri = buffer.toByteArray();

                Path klasor = Paths.get("gelen_dosyalar");
                Files.createDirectories(klasor);
                Path hedef = benzersizDosyaYolu(klasor, dosyaAdi);
                Files.write(hedef, veri, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

                final String hedefKisi;
                if (alici.isEmpty()) {
                    hedefKisi = "Herkes";
                } else {
                    hedefKisi = alici;
                }
                final boolean kayitDurumu = basarili;
                final long alinanToplam = alinan;
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        String stil;
                        if (kayitDurumu) {
                            stil = "basari";
                        } else {
                            stil = "tehlike";
                        }
                        ui.logEkle("[DOSYA]",
                                gonderen + " -> " + hedefKisi + ": " + dosyaAdi + " (" + alinanToplam + " byte)",
                                stil);
                    }
                });

                if (!basarili) {
                    tekKisiyeBildir(gonderen,
                            LOG + "|Dosya eksik alindi. Beklenen=" + boyut + ", alinan=" + alinan);
                    return;
                }

                if (alici.isEmpty()) {
                    List<ClientBaglantisi> hedefler = new ArrayList<>();
                    for (ClientBaglantisi baglanti : baglilar.values()) {
                        if (!baglanti.kullaniciAdi.equals(gonderen)) {
                            hedefler.add(baglanti);
                        }
                    }

                    int teslimSayisi = dosyayiAlicilaraIlet(hedefler, gonderen, dosyaAdi, veri, false);
                    tekKisiyeBildir(gonderen,
                            FILE_ALINDI + "|" + gonderen + "|" + dosyaAdi + "|" + boyut + "|" + (teslimSayisi > 0));
                    tekKisiyeBildir(gonderen,
                            LOG + "|" + dosyaAdi + " dosyasi " + teslimSayisi + " istemciye iletildi.");
                } else {
                    ClientBaglantisi hedefBaglanti = baglilar.get(alici);
                    if (hedefBaglanti == null) {
                        tekKisiyeBildir(gonderen,
                                FILE_ALINDI_OZEL + "|" + gonderen + "|" + alici + "|" + dosyaAdi + "|" + boyut + "|false");
                        tekKisiyeBildir(gonderen,
                                LOG + "|'" + alici + "' cevrimdisi. Dosya sadece sunucuya kaydedildi.");
                    } else {
                        int teslimSayisi = dosyayiAlicilaraIlet(Collections.singletonList(hedefBaglanti),
                                gonderen, dosyaAdi, veri, true);
                        boolean iletildi = teslimSayisi > 0;
                        tekKisiyeBildir(gonderen,
                                FILE_ALINDI_OZEL + "|" + gonderen + "|" + alici + "|" + dosyaAdi + "|" + boyut + "|" + iletildi);
                        if (iletildi) {
                            tekKisiyeBildir(gonderen, LOG + "|" + dosyaAdi + " dosyasi '" + alici + "' istemcisine iletildi.");
                        } else {
                            tekKisiyeBildir(gonderen, LOG + "|" + dosyaAdi + " dosyasi '" + alici + "' istemcisine iletilemedi.");
                        }
                    }
                }

                if (dosyaAdi.toLowerCase().endsWith(".txt")) {
                    String icerik = new String(veri, StandardCharsets.UTF_8);
                    String txtMesaj = TXT_ICERIK + "|" + gonderen + "|" + dosyaAdi + "|" + icerik;
                    if (alici.isEmpty()) {
                        herkeseBildir(txtMesaj, null);
                    } else {
                        sadeceBildir(gonderen, alici, txtMesaj);
                    }
                }
            } catch (IOException e) {
                final String hata = e.getMessage();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        ui.logEkle("[HATA]", "Dosya alim hatasi: " + hata, "tehlike");
                    }
                });
            }
        }
    }

    private Path benzersizDosyaYolu(Path klasor, String dosyaAdi) {
        Path aday = klasor.resolve(dosyaAdi);
        if (!Files.exists(aday)) {
            return aday;
        }

        String ad = dosyaAdi;
        String uzanti = "";
        int nokta = dosyaAdi.lastIndexOf('.');
        if (nokta > 0) {
            ad = dosyaAdi.substring(0, nokta);
            uzanti = dosyaAdi.substring(nokta);
        }

        String zaman = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        return klasor.resolve(ad + "_" + zaman + uzanti);
    }

    private static class ClientBaglantisi {
        final String kullaniciAdi;
        final Socket socket;
        final PrintWriter writer;
        final String host;
        volatile int filePort = -1;

        ClientBaglantisi(String kullaniciAdi, Socket socket, PrintWriter writer, String host) {
            this.kullaniciAdi = kullaniciAdi;
            this.socket = socket;
            this.writer = writer;
            this.host = host;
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
                ServerSwing ui = new ServerSwing();
                Server sunucu = new Server(ui);
                ui.setSunucu(sunucu);
                ui.setVisible(true);
            }
        });
    }
}
