import swing.ServerSwing;
import javax.swing.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Server implements ServerSwing.SunucuOlaylari {

    private final Map<String, ClientBaglantisi> baglilar = new ConcurrentHashMap<>();

    private ServerSocket sunucuSoketi;
    private ServerSocket dosyaSunucuSoketi;
    private volatile boolean calisiyorMu = false;

    private final ServerSwing ui;

    public Server(ServerSwing ui) {
        this.ui = ui;
    }

    private void uiCalistir(Runnable gorev) {
        SwingUtilities.invokeLater(gorev);
    }

    private void uiLogla(String etiket, String mesaj, String stil) {
        uiCalistir(new Runnable() {
            @Override
            public void run() {
                ui.logEkle(etiket, mesaj, stil);
            }
        });
    }

    @Override
    public synchronized void baslat(int port) {
        if (calisiyorMu) {
            return;
        }
        Thread t = new Thread(new KabulThread(port), "SunucuKabulIsParcacigi");
        t.start();
    }

    @Override
    public synchronized void durdur() {
        if (!calisiyorMu) {
            return;
        }
        calisiyorMu = false;
        herkeseBildir("LOG|Sunucu kapatiliyor...", null);

        List<ClientBaglantisi> kopya = new ArrayList<>(baglilar.values());
        baglilar.clear();
        for (ClientBaglantisi b : kopya) {
            try {
                b.soket.close();
            } catch (IOException ignored) {
            }
        }
        try {
            if (sunucuSoketi != null)
                sunucuSoketi.close();
        } catch (IOException ignored) {
        }
        try {
            if (dosyaSunucuSoketi != null)
                dosyaSunucuSoketi.close();
        } catch (IOException ignored) {
        }

        uiCalistir(new Runnable() {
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
                giris.getValue().yazar.println(mesaj);
            }
        }
    }

    synchronized void sadeceBildir(String kullanici1, String kullanici2, String mesaj) {
        ClientBaglantisi ilk = baglilar.get(kullanici1);
        ClientBaglantisi ikinci = baglilar.get(kullanici2);
        if (ilk != null)
            ilk.yazar.println(mesaj);
        if (ikinci != null && !kullanici2.equals(kullanici1))
            ikinci.yazar.println(mesaj);
    }

    synchronized void tekKisiyeBildir(String kullaniciAdi, String mesaj) {
        ClientBaglantisi b = baglilar.get(kullaniciAdi);
        if (b != null)
            b.yazar.println(mesaj);
    }

    synchronized void listeGuncelle() {
        List<String> adlar = new ArrayList<>(baglilar.keySet());
        adlar.sort(String.CASE_INSENSITIVE_ORDER);
        herkeseBildir("USER_LIST|" + String.join(",", adlar), null);
        final int sayi = adlar.size();
        uiCalistir(new Runnable() {
            @Override
            public void run() {
                ui.kullaniciListesiniGuncelle(adlar);
                ui.bagliSayisiGuncelle(sayi);
            }
        });
    }

    private int dosyayiAlicilaraIlet(List<ClientBaglantisi> alicilar, String gonderen,
            String dosyaAdi, byte[] veri, boolean ozelMi) {
        int teslim = 0;
        for (ClientBaglantisi alici : alicilar) {
            if (alici.dosyaPortu <= 0)
                continue;
            try (Socket geciciSoket = new Socket()) {
                geciciSoket.connect(new InetSocketAddress(alici.adres, alici.dosyaPortu), 5000);
                DataOutputStream dos = new DataOutputStream(geciciSoket.getOutputStream());
                dos.writeUTF(gonderen);
                dos.writeUTF(dosyaAdi);
                dos.writeLong(veri.length);
                dos.writeBoolean(ozelMi);
                dos.write(veri);
                dos.flush();
                teslim++;
            } catch (IOException e) {
                uiLogla("[HATA]", "Dosya iletimi basarisiz " + alici.kullaniciAdi + ": " + e.getMessage(), "tehlike");
            }
        }
        return teslim;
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
                uiCalistir(new Runnable() {
                    @Override
                    public void run() {
                        ui.durumuGuncelle(true, port);
                        ui.logEkle("[BASLAT]", port + " portunda dinleniyor.", "basari");
                        ui.altDurumGuncelle("Sunucu hazir. Dosya portu: " + (port + 1));
                    }
                });
                new Thread(new DosyaAliciSunucu(port + 1), "DosyaAlimIsParcacigi").start();
                while (calisiyorMu) {
                    Socket gelen = sunucuSoketi.accept();
                    new Thread(new IstemciIsleyici(gelen), "IstemciIsleyiciIsParcacigi").start();
                }
            } catch (IOException e) {
                if (calisiyorMu) {
                    uiLogla("[HATA]", "Sunucu hatasi: " + e.getMessage(), "tehlike");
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
            uiLogla("[BAGLANTI]", "Yeni baglanti: " + soket.getInetAddress().getHostAddress(), "bilgi");
        }

        @Override
        public void run() {
            try {
                BufferedReader okuyucu = new BufferedReader(
                        new InputStreamReader(soket.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter yazar = new PrintWriter(
                        new OutputStreamWriter(soket.getOutputStream(), StandardCharsets.UTF_8), true);

                String ilk = okuyucu.readLine();
                if (ilk == null || !ilk.startsWith("CONNECT|")) {
                    soket.close();
                    return;
                }

                kullaniciAdi = ilk.split("\\|", 2)[1].trim();
                if (kullaniciAdi.isEmpty()) {
                    yazar.println("LOG|Kullanici adi bos olamaz.");
                    soket.close();
                    return;
                }
                if (baglilar.containsKey(kullaniciAdi)) {
                    yazar.println("LOG|Bu kullanici adi zaten kullaniliyor.");
                    soket.close();
                    return;
                }

                baglanti = new ClientBaglantisi(kullaniciAdi, soket, yazar,
                        soket.getInetAddress().getHostAddress());
                baglilar.put(kullaniciAdi, baglanti);
                listeGuncelle();
                herkeseBildir("MESSAGE|Sistem|" + kullaniciAdi + " katildi.", kullaniciAdi);
                uiLogla("[+]", kullaniciAdi + " baglandi.", "basari");

                String satir;
                while ((satir = okuyucu.readLine()) != null) {
                    String[] p = satir.split("\\|", -1);
                    String komut = p[0];

                    if ("MESSAGE".equals(komut) && p.length >= 3) {
                        herkeseBildir(satir, null);
                        uiLogla("[MSG]", kullaniciAdi + ": " + p[2], "bilgi");

                    } else if ("PRIVATE".equals(komut) && p.length >= 4) {
                        ClientBaglantisi alici = baglilar.get(p[2]);
                        if (alici != null) {
                            alici.yazar.println(satir);
                            yazar.println(satir);
                        } else {
                            yazar.println("LOG|'" + p[2] + "' bulunamadi.");
                        }
                        uiLogla("[OZEL]", kullaniciAdi + " -> " + p[2], "bilgi");

                    } else if ("REGISTER_FILE_PORT".equals(komut) && p.length >= 2) {
                        try {
                            baglanti.dosyaPortu = Integer.parseInt(p[1]);
                            uiLogla("[DOSYA]", kullaniciAdi + " dosya portu: " + baglanti.dosyaPortu, "bilgi");
                        } catch (NumberFormatException ex) {
                            yazar.println("LOG|Gecersiz dosya portu bildirildi.");
                        }

                    } else if ("DISCONNECT".equals(komut)) {
                        return;
                    }
                }
            } catch (IOException ignored) {
            } finally {
                if (kullaniciAdi != null && baglanti != null) {
                    baglilar.remove(kullaniciAdi, baglanti);
                    listeGuncelle();
                    herkeseBildir("MESSAGE|Sistem|" + kullaniciAdi + " ayrildi.", null);
                    uiLogla("[-]", kullaniciAdi + " baglantisi kesildi.", "tehlike");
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
                uiLogla("[DOSYA]", "Dosya alim portu: " + port, "bilgi");
                while (calisiyorMu) {
                    Socket s = dosyaSunucuSoketi.accept();
                    new Thread(new DosyaAlimThread(s), "DosyaAlimIslemeParcacigi").start();
                }
            } catch (IOException e) {
                if (calisiyorMu) {
                    uiLogla("[HATA]", "Dosya sunucu hatasi: " + e.getMessage(), "tehlike");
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
            try (Socket ds = soket;
                    DataInputStream dis = new DataInputStream(ds.getInputStream())) {

                String gonderen = dis.readUTF();
                String alici = dis.readUTF();
                String dosyaAdi = dis.readUTF();
                long boyut = dis.readLong();

                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] tampon = new byte[8192];
                long alinan = 0;
                while (alinan < boyut) {
                    int okunan = dis.read(tampon, 0, (int) Math.min(tampon.length, boyut - alinan));
                    if (okunan == -1)
                        break;
                    buffer.write(tampon, 0, okunan);
                    alinan += okunan;
                }

                boolean basarili = alinan == boyut;
                byte[] veri = buffer.toByteArray();

                Path klasor = Paths.get("gelen_dosyalar");
                Files.createDirectories(klasor);
                Path hedefYol = benzersizDosyaYolu(klasor, dosyaAdi);
                Files.write(hedefYol, veri, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

                String hedefKisi;
                if (alici.isEmpty())
                    hedefKisi = "Herkes";
                else
                    hedefKisi = alici;
                String stil;
                if (basarili)
                    stil = "basari";
                else
                    stil = "tehlike";
                uiLogla("[DOSYA]", gonderen + " -> " + hedefKisi + ": " + dosyaAdi + " (" + alinan + " byte)", stil);
                if (!basarili) {
                    tekKisiyeBildir(gonderen,
                            "LOG|Dosya eksik alindi. Beklenen=" + boyut + ", alinan=" + alinan);
                    return;
                }
                if (alici.isEmpty()) {
                    List<ClientBaglantisi> hedefler = new ArrayList<>();
                    for (ClientBaglantisi b : baglilar.values()) {
                        if (!b.kullaniciAdi.equals(gonderen))
                            hedefler.add(b);
                    }
                    int teslim = dosyayiAlicilaraIlet(hedefler, gonderen, dosyaAdi, veri, false);
                    tekKisiyeBildir(gonderen,
                            "FILE_ALINDI|" + gonderen + "|" + dosyaAdi + "|" + boyut + "|" + (teslim > 0));
                    tekKisiyeBildir(gonderen,
                            "LOG|" + dosyaAdi + " dosyasi " + teslim + " istemciye iletildi.");
                } else {
                    ClientBaglantisi hedefBaglanti = baglilar.get(alici);
                    if (hedefBaglanti == null) {
                        tekKisiyeBildir(gonderen,
                                "FILE_ALINDI_OZEL|" + gonderen + "|" + alici + "|" + dosyaAdi + "|" + boyut + "|false");
                        tekKisiyeBildir(gonderen,
                                "LOG|'" + alici + "' cevrimdisi. Dosya sadece sunucuya kaydedildi.");
                    } else {
                        int teslim = dosyayiAlicilaraIlet(
                                Collections.singletonList(hedefBaglanti), gonderen, dosyaAdi, veri, true);
                        boolean iletildi = teslim > 0;
                        tekKisiyeBildir(gonderen,
                                "FILE_ALINDI_OZEL|" + gonderen + "|" + alici + "|" + dosyaAdi + "|" + boyut + "|"
                                        + iletildi);
                        if (iletildi) {
                            tekKisiyeBildir(gonderen,
                                    "LOG|" + dosyaAdi + " dosyasi '" + alici + "' istemcisine iletildi.");
                        } else {
                            tekKisiyeBildir(gonderen,
                                    "LOG|" + dosyaAdi + " dosyasi '" + alici + "' istemcisine iletilemedi.");
                        }
                    }
                }
                if (dosyaAdi.toLowerCase().endsWith(".txt")) {
                    String txtMesaj = "TXT_ICERIK|" + gonderen + "|" + dosyaAdi + "|"
                            + new String(veri, StandardCharsets.UTF_8);
                    if (alici.isEmpty()) {
                        herkeseBildir(txtMesaj, null);
                    } else {
                        sadeceBildir(gonderen, alici, txtMesaj);
                    }
                }
            } catch (IOException e) {
                uiLogla("[HATA]", "Dosya alim hatasi: " + e.getMessage(), "tehlike");
            }
        }
    }

    private Path benzersizDosyaYolu(Path klasor, String dosyaAdi) {
        Path aday = klasor.resolve(dosyaAdi);
        if (!Files.exists(aday))
            return aday;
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
        final Socket soket;
        final PrintWriter yazar;
        final String adres;
        volatile int dosyaPortu = -1;

        ClientBaglantisi(String kullaniciAdi, Socket soket, PrintWriter yazar, String adres) {
            this.kullaniciAdi = kullaniciAdi;
            this.soket = soket;
            this.yazar = yazar;
            this.adres = adres;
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