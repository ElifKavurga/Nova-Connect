package swing;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class ServerSwing extends JFrame {
    public interface SunucuOlaylari {
        void baslat(int port);
        void durdur();
    }

    private static final String CARD_LOGIN = "LOGIN";
    private static final String CARD_SERVER = "SERVER";
    private static final String ADMIN_KULLANICI = "admin";
    private static final String ADMIN_SIFRE = "1234";
    private static final String PATH_SETTINGS = "src/ikonlar/icon_settings.png";
    private static final String PATH_USER = "src/ikonlar/icon_user.png";
    private static final String PATH_LOCK = "src/ikonlar/icon_lock.png";
    private static final String FALLBACK_SETTINGS = "src/ikonlar/icon_settings.png";
    private static final String FALLBACK_USER = "src/ikonlar/icon_user.png";
    private static final String FALLBACK_LOCK = "src/ikonlar/icon_lock.png";
    private static final Color RENK_ARKA_PLAN = new Color(0x1B, 0x1F, 0x2A);
    private static final Color RENK_PANEL = new Color(0x23, 0x28, 0x38);
    private static final Color RENK_PANEL_KOYU = new Color(0x16, 0x19, 0x24);
    private static final Color RENK_VURGU = new Color(0x6C, 0x63, 0xFF);
    private static final Color RENK_BASARI = new Color(0x2E, 0xCC, 0x71);
    private static final Color RENK_TEHLIKE = new Color(0xE7, 0x4C, 0x3C);
    private static final Color RENK_METIN = new Color(0xE8, 0xEA, 0xF0);
    private static final Color RENK_SOLUK = new Color(0x7F, 0x8C, 0xAD);
    private static final Color RENK_SINIR = new Color(0x2E, 0x34, 0x4D);
    private static final Color RENK_GIRIS = new Color(0x1A, 0x1E, 0x2E);
    private static final Font FONT_BASLIK = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font FONT_LOGIN = new Font("Segoe UI", Font.BOLD, 28);
    private static final Font FONT_ALT = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_NORMAL = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_KUCUK = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_BUTON = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 12);

    private SunucuOlaylari sunucu;
    private CardLayout kartYerlesimi;
    private JPanel kartPaneli;
    private JTextField adminKullaniciAlani, loginPortAlani;
    private JPasswordField adminSifreAlani;
    private JButton adminGirisButonu, baslatButonu;
    private JLabel baslikEtiketi, durumEtiketi, bagliSayisiEtiketi, altDurumEtiketi, portBilgiEtiketi;
    private DefaultListModel<String> kullaniciListeModeli;
    private JList<String> kullaniciListesi;
    private JTextPane logAlani;
    private StyledDocument logDoc;
    private boolean calisiyorMu, girisOnaylandiMi;
    private int secilenPort = 5555;

    public ServerSwing() {
        initComponents();
        initLayout();
        initStyles();
        initEvents();
        kartGoster(CARD_LOGIN);
        logEkle("[SISTEM]", "Nova-Connect Server hazir. Admin girisi bekleniyor.", "bilgi");
    }

    public void setSunucu(SunucuOlaylari s) { sunucu = s; }

    private void initComponents() {
        adminKullaniciAlani = new JTextField(18);
        loginPortAlani = new JTextField("5555", 18);
        adminSifreAlani = new JPasswordField(18);
        adminGirisButonu = new JButton("Yonetici Girisi");
        baslikEtiketi = new JLabel("Nova-Connect | SERVER");
        durumEtiketi = new JLabel("Durduruldu");
        bagliSayisiEtiketi = new JLabel("Bagli: 0 kullanici");
        portBilgiEtiketi = new JLabel("Port: 5555");
        baslatButonu = new JButton("Sunucuyu Baslat");
        kullaniciListeModeli = new DefaultListModel<>();
        kullaniciListesi = new JList<>(kullaniciListeModeli);
        kullaniciListesi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        logAlani = new JTextPane(); logAlani.setEditable(false); logDoc = logAlani.getStyledDocument();
        altDurumEtiketi = new JLabel("Hazir");
    }

    private void initLayout() {
        setTitle("Nova-Connect - Server");
        setSize(1000, 680);
        setMinimumSize(new Dimension(840, 560));
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);
        kartYerlesimi = new CardLayout();
        kartPaneli = new JPanel(kartYerlesimi);
        kartPaneli.setBackground(RENK_ARKA_PLAN);
        kartPaneli.add(olusturLoginKart(), CARD_LOGIN);
        kartPaneli.add(olusturServerKart(), CARD_SERVER);
        setContentPane(kartPaneli);
    }
    private JPanel olusturLoginKart() {
        JPanel kok = new JPanel(new GridBagLayout());
        kok.setBackground(RENK_ARKA_PLAN);
        JPanel kart = new JPanel(new GridBagLayout());
        kart.setBackground(RENK_PANEL);
        kart.setBorder(new CompoundBorder(new LineBorder(RENK_SINIR, 1, true), new EmptyBorder(24, 28, 24, 28)));
        kart.setPreferredSize(new Dimension(440, 520));

        JPanel icerik = new JPanel(new GridBagLayout());
        icerik.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.fill = GridBagConstraints.NONE;

        JLabel ikon = olusturLogoEtiketi(PATH_SETTINGS, FALLBACK_SETTINGS, 100, 100, "SET");
        JLabel baslik = new JLabel("Sistem Yoneticisi Girisi");
        baslik.setFont(FONT_LOGIN); baslik.setForeground(RENK_METIN);
        JLabel alt = new JLabel("Sunucuyu baslatmadan once yonetici girisi gerekli");
        alt.setFont(FONT_NORMAL); alt.setForeground(RENK_SOLUK);

        JPanel portPaneli = formAlani("Port", loginPortAlani);
        JPanel kullaniciPaneli = olusturIkonluFormAlani("Kullanici Adi", adminKullaniciAlani, PATH_USER, FALLBACK_USER, "U");
        JPanel sifrePaneli = olusturIkonluFormAlani("Sifre", adminSifreAlani, PATH_LOCK, FALLBACK_LOCK, "L");
        ayarlaLoginBoyutu(loginPortAlani);
        ayarlaLoginBoyutu(adminKullaniciAlani);
        ayarlaLoginBoyutu(adminSifreAlani);
        ayarlaLoginBoyutu(adminGirisButonu);

        JLabel bilgi = new JLabel("Kullanici adi: admin  |  Sifre: 1234");
        bilgi.setFont(FONT_KUCUK); bilgi.setForeground(RENK_SOLUK);

        gbc.gridy = 0; icerik.add(ikon, gbc);
        gbc.gridy = 1; icerik.add(baslik, gbc);
        gbc.gridy = 2; icerik.add(alt, gbc);
        gbc.gridy = 3; gbc.fill = GridBagConstraints.HORIZONTAL; icerik.add(portPaneli, gbc);
        gbc.gridy = 4; icerik.add(kullaniciPaneli, gbc);
        gbc.gridy = 5; icerik.add(sifrePaneli, gbc);
        gbc.gridy = 6; gbc.fill = GridBagConstraints.NONE; icerik.add(adminGirisButonu, gbc);
        gbc.gridy = 7; icerik.add(bilgi, gbc);

        kart.add(icerik);
        kok.add(kart);
        return kok;
    }

    private JPanel olusturServerKart() {
        JPanel kok = new JPanel(new BorderLayout()); kok.setBackground(RENK_ARKA_PLAN);
        kok.add(olusturUstPanel(), BorderLayout.NORTH); kok.add(olusturOrtaPanel(), BorderLayout.CENTER); kok.add(olusturAltCubugu(), BorderLayout.SOUTH);
        return kok;
    }

    private JPanel olusturUstPanel() {
        JPanel ust = new JPanel(new BorderLayout());
        ust.setBackground(RENK_PANEL_KOYU); ust.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, RENK_SINIR), new EmptyBorder(14, 20, 14, 20)));
        JPanel sol = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)); sol.setOpaque(false);
        JLabel ikon = olusturLogoEtiketi(PATH_SETTINGS, FALLBACK_SETTINGS, 38, 38, "SET");
        ikon.setBorder(new EmptyBorder(0, 0, 0, 0));
        JPanel blok = new JPanel(); blok.setOpaque(false); blok.setLayout(new BoxLayout(blok, BoxLayout.Y_AXIS)); blok.add(baslikEtiketi); blok.add(durumEtiketi);
        sol.add(ikon); sol.add(Box.createHorizontalStrut(10)); sol.add(blok);
        JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0)); sag.setOpaque(false);
        sag.add(portBilgiEtiketi); sag.add(baslatButonu);
        ust.add(sol, BorderLayout.WEST); ust.add(sag, BorderLayout.EAST);
        return ust;
    }

    private JPanel olusturOrtaPanel() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, olusturKullaniciPaneli(), olusturLogPaneli());
        split.setDividerLocation(250); split.setDividerSize(4); split.setBorder(null); split.setContinuousLayout(true); split.setBackground(RENK_SINIR);
        JPanel panel = new JPanel(new BorderLayout()); panel.setBackground(RENK_ARKA_PLAN); panel.add(split);
        return panel;
    }

    private JPanel olusturKullaniciPaneli() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(RENK_PANEL); panel.setBorder(new EmptyBorder(16, 16, 16, 8));
        JPanel baslikPaneli = new JPanel(new BorderLayout()); baslikPaneli.setOpaque(false);
        JLabel baslik = new JLabel("Bagli Kullanicilar"); baslik.setFont(FONT_ALT); baslik.setForeground(RENK_METIN);
        baslikPaneli.add(baslik, BorderLayout.WEST); baslikPaneli.add(bagliSayisiEtiketi, BorderLayout.EAST);
        JScrollPane scroll = new JScrollPane(kullaniciListesi); scroll.setBorder(new LineBorder(RENK_SINIR)); ozelScrollBar(scroll);
        panel.add(baslikPaneli, BorderLayout.NORTH); panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel olusturLogPaneli() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(RENK_PANEL); panel.setBorder(new EmptyBorder(16, 8, 16, 16));
        JPanel baslikPaneli = new JPanel(new BorderLayout()); baslikPaneli.setOpaque(false);
        JLabel baslik = new JLabel("Sunucu Gunlugu"); baslik.setFont(FONT_ALT); baslik.setForeground(RENK_METIN);
        JButton temizle = new JButton("Temizle"); stilIkinci(temizle); temizle.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    logDoc.remove(0, logDoc.getLength());
                } catch (BadLocationException ignored) {
                }
            }
        });
        baslikPaneli.add(baslik, BorderLayout.WEST); baslikPaneli.add(temizle, BorderLayout.EAST);
        JScrollPane scroll = new JScrollPane(logAlani); scroll.setBorder(new LineBorder(RENK_SINIR)); ozelScrollBar(scroll);
        panel.add(baslikPaneli, BorderLayout.NORTH); panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel olusturAltCubugu() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 6));
        panel.setBackground(RENK_PANEL_KOYU); panel.setBorder(new MatteBorder(1, 0, 0, 0, RENK_SINIR));
        JLabel versiyon = new JLabel("Nova-Connect v1.0"); versiyon.setFont(FONT_KUCUK); versiyon.setForeground(RENK_SOLUK);
        altDurumEtiketi.setFont(FONT_KUCUK); altDurumEtiketi.setForeground(RENK_SOLUK);
        panel.add(versiyon); panel.add(altDurumEtiketi);
        return panel;
    }

    private JPanel formAlani(String etiket, JComponent alan) {
        JPanel panel = new JPanel(new BorderLayout(0, 6)); panel.setOpaque(false);
        JLabel lbl = new JLabel(etiket); lbl.setFont(FONT_ALT); lbl.setForeground(RENK_METIN);
        panel.add(lbl, BorderLayout.NORTH); panel.add(alan, BorderLayout.CENTER);
        return panel;
    }

    private JPanel olusturIkonluFormAlani(String etiket, JComponent alan, String ikonYolu,
                                          String alternatifYol, String fallbackMetni) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        JLabel lbl = new JLabel(etiket);
        lbl.setFont(FONT_ALT);
        lbl.setForeground(RENK_METIN);

        JPanel satir = new JPanel(new BorderLayout(10, 0));
        satir.setOpaque(false);
        satir.add(olusturKucukIkon(ikonYolu, alternatifYol, fallbackMetni), BorderLayout.WEST);
        satir.add(alan, BorderLayout.CENTER);

        panel.add(lbl, BorderLayout.NORTH);
        panel.add(satir, BorderLayout.CENTER);
        return panel;
    }

    private JLabel olusturKucukIkon(String anaYol, String alternatifYol, String fallbackMetni) {
        JLabel ikon = olusturLogoEtiketi(anaYol, alternatifYol, 24, 24, fallbackMetni);
        ikon.setPreferredSize(new Dimension(24, 24));
        ikon.setBorder(new CompoundBorder(new LineBorder(RENK_SINIR, 1, true), new EmptyBorder(4, 4, 4, 4)));
        return ikon;
    }

    private void ayarlaLoginBoyutu(JComponent bilesen) {
        Dimension boyut = new Dimension(250, 40);
        bilesen.setPreferredSize(boyut);
        bilesen.setMinimumSize(boyut);
    }

    private JLabel olusturLogoEtiketi(String anaYol, String alternatifYol, int genislik,
                                      int yukseklik, String fallbackMetni) {
        ImageIcon ikon = yukleIkon(anaYol, alternatifYol, genislik, yukseklik);
        if (ikon != null) {
            return new JLabel(ikon);
        }

        JLabel yedek = new JLabel(fallbackMetni, SwingConstants.CENTER);
        yedek.setOpaque(true);
        yedek.setBackground(RENK_VURGU);
        yedek.setForeground(Color.WHITE);
        yedek.setFont(new Font("Segoe UI", Font.BOLD, Math.max(14, genislik / 4)));
        yedek.setPreferredSize(new Dimension(genislik, yukseklik));
        yedek.setBorder(new LineBorder(RENK_SINIR, 1, true));
        return yedek;
    }

    private ImageIcon yukleIkon(String anaYol, String alternatifYol, int genislik, int yukseklik) {
        String[] yollar = { anaYol, alternatifYol };
        for (String yol : yollar) {
            if (yol == null || yol.isBlank()) {
                continue;
            }
            File dosya = new File(yol);
            if (!dosya.exists()) {
                continue;
            }
            ImageIcon ikon = new ImageIcon(dosya.getAbsolutePath());
            if (ikon.getIconWidth() > 0) {
                Image resim = ikon.getImage().getScaledInstance(genislik, yukseklik, Image.SCALE_SMOOTH);
                return new ImageIcon(resim);
            }
        }
        return null;
    }
    private void initStyles() {
        stilGiris(adminKullaniciAlani); stilGiris(loginPortAlani); stilSifre(adminSifreAlani); stilVurgu(adminGirisButonu);
        baslikEtiketi.setFont(FONT_BASLIK); baslikEtiketi.setForeground(RENK_METIN);
        durumEtiketi.setFont(FONT_KUCUK); durumEtiketi.setForeground(RENK_TEHLIKE);
        bagliSayisiEtiketi.setFont(FONT_KUCUK); bagliSayisiEtiketi.setForeground(RENK_SOLUK);
        portBilgiEtiketi.setFont(FONT_NORMAL); portBilgiEtiketi.setForeground(RENK_METIN); stilBaslat(baslatButonu);
        kullaniciListesi.setBackground(RENK_GIRIS); kullaniciListesi.setForeground(RENK_METIN); kullaniciListesi.setFont(FONT_NORMAL); kullaniciListesi.setFixedCellHeight(36); kullaniciListesi.setSelectionBackground(RENK_VURGU); kullaniciListesi.setCellRenderer(new KullaniciRenderer());
        logAlani.setBackground(RENK_GIRIS); logAlani.setForeground(RENK_METIN); logAlani.setFont(FONT_MONO); logAlani.setBorder(new EmptyBorder(8, 10, 8, 10));
        stilEkle("zaman", RENK_SOLUK, false); stilEkle("bilgi", RENK_METIN, false); stilEkle("basari", RENK_BASARI, false); stilEkle("tehlike", RENK_TEHLIKE, false);
    }

    private void initEvents() {
        adminGirisButonu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                adminGirisIslemi();
            }
        });
        adminSifreAlani.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                adminGirisIslemi();
            }
        });
        loginPortAlani.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                adminGirisIslemi();
            }
        });
        baslatButonu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleSunucu();
            }
        });
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (sunucu != null && calisiyorMu) sunucu.durdur();
                System.exit(0);
            }
        });
    }

    private void adminGirisIslemi() {
        String kullanici = adminKullaniciAlani.getText().trim();
        String portMetni = loginPortAlani.getText().trim();
        String sifre = new String(adminSifreAlani.getPassword());
        if (portMetni.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Port bos olamaz.", "Eksik Bilgi", JOptionPane.WARNING_MESSAGE);
            loginPortAlani.requestFocus();
            return;
        }
        try {
            Integer.parseInt(portMetni);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Gecerli bir port numarasi girin.", "Hata", JOptionPane.WARNING_MESSAGE);
            loginPortAlani.requestFocus();
            return;
        }
        if (!ADMIN_KULLANICI.equals(kullanici) || !ADMIN_SIFRE.equals(sifre)) {
            JOptionPane.showMessageDialog(this, "Yonetici bilgileri hatali.", "Giris Basarisiz", JOptionPane.ERROR_MESSAGE);
            adminSifreAlani.selectAll(); adminSifreAlani.requestFocus();
            return;
        }
        girisOnaylandiMi = true;
        secilenPort = Integer.parseInt(portMetni);
        portBilgiEtiketi.setText("Port: " + secilenPort);
        kartGoster(CARD_SERVER);
        altDurumGuncelle("Yonetici dogrulandi. Sunucu baslatilmaya hazir.");
        logEkle("[ADMIN]", "Yonetici girisi basarili.", "basari");
    }

    private void toggleSunucu() {
        if (sunucu == null || !girisOnaylandiMi) return;
        if (!calisiyorMu) {
            sunucu.baslat(secilenPort);
        } else {
            sunucu.durdur();
        }
    }

    private void kartGoster(String kart) { kartYerlesimi.show(kartPaneli, kart); }

    public void logEkle(String etiket, String mesaj, String stil) {
        try {
            String zaman = "[" + new SimpleDateFormat("HH:mm:ss").format(new Date()) + "] ";
            logDoc.insertString(logDoc.getLength(), zaman, logDoc.getStyle("zaman"));
            logDoc.insertString(logDoc.getLength(), etiket + " ", logDoc.getStyle(stil));
            logDoc.insertString(logDoc.getLength(), mesaj + "\n", logDoc.getStyle("bilgi"));
            logAlani.setCaretPosition(logDoc.getLength());
        } catch (BadLocationException ignored) {}
    }

    public void kullaniciListesiniGuncelle(List<String> adlar) { kullaniciListeModeli.clear(); for (String ad : adlar) kullaniciListeModeli.addElement(ad); }
    public void bagliSayisiGuncelle(int sayi) { bagliSayisiEtiketi.setText("Bagli: " + sayi + " kullanici"); }
    public void durumuGuncelle(boolean calisiyor, int port) {
        calisiyorMu = calisiyor;
        if (port > 0) {
            secilenPort = port;
        }
        portBilgiEtiketi.setText("Port: " + secilenPort);
        if (calisiyor) {
            durumEtiketi.setForeground(RENK_BASARI); durumEtiketi.setText("Calisiyor - Port: " + secilenPort); baslatButonu.setText("Sunucuyu Durdur"); baslatButonu.setBackground(RENK_TEHLIKE); altDurumGuncelle("Sunucu calisiyor.");
        } else {
            durumEtiketi.setForeground(RENK_TEHLIKE); durumEtiketi.setText("Durduruldu"); baslatButonu.setText("Sunucuyu Baslat"); baslatButonu.setBackground(RENK_BASARI); altDurumGuncelle("Sunucu kapali. Yeniden baslatmaya hazir.");
        }
    }
    public void altDurumGuncelle(String mesaj) { altDurumEtiketi.setText(mesaj); }

    private void stilEkle(String ad, Color renk, boolean italik) { Style stil = logDoc.addStyle(ad, null); StyleConstants.setForeground(stil, renk); StyleConstants.setItalic(stil, italik); StyleConstants.setFontFamily(stil, "Consolas"); StyleConstants.setFontSize(stil, 12); }
    private void stilGiris(JTextField alan) { alan.setFont(FONT_NORMAL); alan.setBackground(RENK_GIRIS); alan.setForeground(RENK_METIN); alan.setCaretColor(RENK_VURGU); alan.setBorder(new CompoundBorder(new LineBorder(RENK_SINIR, 1, true), new EmptyBorder(8, 10, 8, 10))); }
    private void stilSifre(JPasswordField alan) { alan.setFont(FONT_NORMAL); alan.setBackground(RENK_GIRIS); alan.setForeground(RENK_METIN); alan.setCaretColor(RENK_VURGU); alan.setBorder(new CompoundBorder(new LineBorder(RENK_SINIR, 1, true), new EmptyBorder(8, 10, 8, 10))); }
    private void stilVurgu(JButton buton) { buton.setFont(FONT_BUTON); buton.setBackground(RENK_VURGU); buton.setForeground(Color.WHITE); buton.setFocusPainted(false); buton.setBorderPainted(false); buton.setOpaque(true); buton.setBorder(new EmptyBorder(10, 18, 10, 18)); buton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); }
    private void stilBaslat(JButton buton) { buton.setFont(FONT_BUTON); buton.setBackground(RENK_BASARI); buton.setForeground(Color.WHITE); buton.setFocusPainted(false); buton.setBorderPainted(false); buton.setOpaque(true); buton.setBorder(new EmptyBorder(8, 18, 8, 18)); buton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); }
    private void stilIkinci(JButton buton) { buton.setFont(FONT_KUCUK); buton.setBackground(RENK_PANEL_KOYU); buton.setForeground(RENK_SOLUK); buton.setFocusPainted(false); buton.setBorderPainted(false); buton.setOpaque(true); buton.setBorder(new EmptyBorder(6, 12, 6, 12)); buton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); }
    private void ozelScrollBar(JScrollPane scroll) { scroll.setBackground(RENK_GIRIS); scroll.getViewport().setBackground(RENK_GIRIS); scroll.getVerticalScrollBar().setUI(new KoyuScrollBarUI()); scroll.getHorizontalScrollBar().setUI(new KoyuScrollBarUI()); }

    private class KullaniciRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> liste, Object deger, int index, boolean secili, boolean odakli) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(liste, deger, index, secili, odakli);
            lbl.setFont(FONT_NORMAL); lbl.setBorder(new EmptyBorder(4, 12, 4, 12)); lbl.setText("[" + deger + "]");
            if (!secili) {
                if (index % 2 == 0) {
                    lbl.setBackground(RENK_GIRIS);
                } else {
                    lbl.setBackground(RENK_PANEL_KOYU);
                }
                lbl.setForeground(RENK_METIN);
            }
            return lbl;
        }
    }

    private static class KoyuScrollBarUI extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() { thumbColor = new Color(0x6C, 0x63, 0xFF, 160); trackColor = new Color(0x1A, 0x1E, 0x2E); }
        @Override protected JButton createDecreaseButton(int o) { return bosButon(); }
        @Override protected JButton createIncreaseButton(int o) { return bosButon(); }
        private JButton bosButon() { JButton buton = new JButton(); buton.setPreferredSize(new Dimension(0, 0)); return buton; }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(thumbColor);
            g2.fill(new RoundRectangle2D.Float(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8));
            g2.dispose();
        }
    }
}
