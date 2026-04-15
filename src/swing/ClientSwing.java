package swing;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.BadLocationException;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class ClientSwing extends JFrame {
    public interface IstemciOlaylari {
        void baglan(String ip, int port, String kullaniciAdi);
        void baglantiKes();
        void mesajGonder(String metin);
        void dosyaGonder(String dosyaYolu, String alici);
    }

    private static final String CARD_LOGIN = "LOGIN";
    private static final String CARD_CHAT = "CHAT";
    private static final String CLIENT_SIFRESI = "malatya44";

    private static final String PATH_BANK = "src/ikonlar/bank.png";
    private static final String PATH_USER = "src/ikonlar/icon_user.png";
    private static final String PATH_LOCK = "src/ikonlar/icon_lock.png";
    private static final String FALLBACK_BANK = "src/ikonlar/bank.png";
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

    private static final Font FONT_BASLIK = new Font("Segoe UI", Font.BOLD, 20);
    private static final Font FONT_LOGIN = new Font("Segoe UI", Font.BOLD, 28);
    private static final Font FONT_ALT = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_NORMAL = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_KUCUK = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_BUTON = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 12);

    private IstemciOlaylari istemci;
    private CardLayout kartYerlesimi;
    private JPanel kartPaneli;

    private JTextField loginIpAlani;
    private JTextField loginPortAlani;
    private JTextField loginKullaniciAdiAlani;
    private JPasswordField loginSifreAlani;
    private JButton loginButonu;

    private JLabel baslikEtiketi;
    private JLabel durumEtiketi;
    private JLabel baglantiBilgiEtiketi;
    private JLabel seciliDosyaEtiketi;
    private JLabel aliciEtiketi;
    private JLabel altDurumEtiketi;

    private JTextField mesajAlani;
    private JButton cikisButonu;
    private JButton gonderiButonu;
    private JButton dosyaSecButonu;
    private JButton dosyaGonderButonu;

    private DefaultListModel<String> cevrimiciListeModeli;
    private JList<String> cevrimiciListesi;
    private JTextPane sohbetAlani;
    private JTextPane logAlani;
    private StyledDocument sohbetDoc;
    private StyledDocument logDoc;

    private boolean bagliMi;
    private boolean girisOnaylandiMi;
    private String seciliDosyaYolu;
    private String seciliAlici;
    private String aktifKullaniciAdi = "";
    private String aktifIp = "";
    private int aktifPort = -1;

    public ClientSwing() {
        initComponents();
        initLayout();
        initStyles();
        initEvents();
        baglantiBilesenleriniAyarla(false);
        kartGoster(CARD_LOGIN);
        logEkle("[SISTEM]", "Nova-Connect Client hazir.", "bilgi");
    }

    public void setIstemci(IstemciOlaylari i) {
        istemci = i;
    }

    private void initComponents() {
        loginIpAlani = new JTextField("127.0.0.1", 18);
        loginPortAlani = new JTextField("5555", 18);
        loginKullaniciAdiAlani = new JTextField(18);
        loginSifreAlani = new JPasswordField(18);
        loginButonu = new JButton("Giris Yap");

        baslikEtiketi = new JLabel("Nova-Connect | CLIENT");
        durumEtiketi = new JLabel("Bagli Degil");
        baglantiBilgiEtiketi = new JLabel("Hesap: - | Sunucu: -");
        cikisButonu = new JButton("Cikis");

        cevrimiciListeModeli = new DefaultListModel<>();
        cevrimiciListesi = new JList<>(cevrimiciListeModeli);
        cevrimiciListesi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        sohbetAlani = new JTextPane();
        sohbetAlani.setEditable(false);
        sohbetDoc = sohbetAlani.getStyledDocument();

        mesajAlani = new JTextField();
        mesajAlani.setToolTipText("Mesaj. Ozel mesaj: @kullaniciAdi metin");
        gonderiButonu = new JButton("Gonder");

        dosyaSecButonu = new JButton("Dosya Sec");
        seciliDosyaEtiketi = new JLabel("Dosya secilmedi");
        aliciEtiketi = new JLabel("Alici: [Herkes]");
        dosyaGonderButonu = new JButton("Yukle");

        logAlani = new JTextPane();
        logAlani.setEditable(false);
        logDoc = logAlani.getStyledDocument();

        altDurumEtiketi = new JLabel("Hazir");
    }

    private void initLayout() {
        setTitle("Nova-Connect - Client");
        setSize(1200, 760);
        setMinimumSize(new Dimension(980, 640));
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);

        kartYerlesimi = new CardLayout();
        kartPaneli = new JPanel(kartYerlesimi);
        kartPaneli.setBackground(RENK_ARKA_PLAN);
        kartPaneli.add(olusturLoginKart(), CARD_LOGIN);
        kartPaneli.add(olusturChatKart(), CARD_CHAT);
        setContentPane(kartPaneli);
    }

    private JPanel olusturLoginKart() {
        JPanel kok = new JPanel(new GridBagLayout());
        kok.setBackground(RENK_ARKA_PLAN);

        JPanel kart = new JPanel(new GridBagLayout());
        kart.setBackground(RENK_PANEL);
        kart.setBorder(new CompoundBorder(
                new LineBorder(RENK_SINIR, 1, true),
                new EmptyBorder(24, 28, 32, 28)));
        kart.setPreferredSize(new Dimension(450, 590));

        JPanel icerik = new JPanel(new GridBagLayout());
        icerik.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel logo = olusturLogoEtiketi(PATH_BANK, FALLBACK_BANK, 100, 100, "BANK");
        JLabel baslik = new JLabel("Guvenli Giris", SwingConstants.CENTER);
        baslik.setFont(FONT_LOGIN);
        baslik.setForeground(RENK_METIN);

        JLabel alt = new JLabel("Sunucu bilgilerinizi girip oturum acin", SwingConstants.CENTER);
        alt.setFont(FONT_NORMAL);
        alt.setForeground(RENK_SOLUK);

        ayarlaLoginBoyutu(loginIpAlani);
        ayarlaLoginBoyutu(loginPortAlani);
        ayarlaLoginBoyutu(loginKullaniciAdiAlani);
        ayarlaLoginBoyutu(loginSifreAlani);
        ayarlaLoginBoyutu(loginButonu);

        JPanel ipPanel = formAlani("IP", loginIpAlani);
        JPanel portPanel = formAlani("Port", loginPortAlani);
        JPanel kullaniciPanel = olusturIkonluFormAlani(
                "Kullanici Adi", loginKullaniciAdiAlani, PATH_USER, FALLBACK_USER, "U");
        JPanel sifrePanel = olusturIkonluFormAlani(
                "Sifre", loginSifreAlani, PATH_LOCK, FALLBACK_LOCK, "L");

        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.NONE;
        icerik.add(logo, gbc);

        gbc.gridy = 1;
        icerik.add(baslik, gbc);

        gbc.gridy = 2;
        icerik.add(alt, gbc);

        gbc.gridy = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        icerik.add(ipPanel, gbc);

        gbc.gridy = 4;
        icerik.add(portPanel, gbc);

        gbc.gridy = 5;
        icerik.add(kullaniciPanel, gbc);

        gbc.gridy = 6;
        icerik.add(sifrePanel, gbc);

        gbc.gridy = 7;
        gbc.fill = GridBagConstraints.NONE;
        icerik.add(loginButonu, gbc);

        kart.add(icerik);
        kok.add(kart);
        return kok;
    }

    private JPanel olusturChatKart() {
        JPanel kok = new JPanel(new BorderLayout());
        kok.setBackground(RENK_ARKA_PLAN);
        kok.add(olusturUstPanel(), BorderLayout.NORTH);
        kok.add(olusturOrtaPanel(), BorderLayout.CENTER);
        kok.add(olusturAltCubugu(), BorderLayout.SOUTH);
        return kok;
    }

    private JPanel olusturUstPanel() {
        JPanel ust = new JPanel(new BorderLayout(0, 6));
        ust.setBackground(RENK_PANEL_KOYU);
        ust.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, RENK_SINIR),
                new EmptyBorder(12, 20, 12, 20)));

        JPanel sol = new JPanel();
        sol.setOpaque(false);
        sol.setLayout(new BoxLayout(sol, BoxLayout.Y_AXIS));

        JLabel ikon = olusturLogoEtiketi(PATH_BANK, FALLBACK_BANK, 38, 38, "BANK");
        ikon.setBorder(new EmptyBorder(0, 0, 0, 0));

        JPanel logoSatiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        logoSatiri.setOpaque(false);
        logoSatiri.add(ikon);
        logoSatiri.add(baslikEtiketi);

        sol.add(logoSatiri);
        sol.add(Box.createVerticalStrut(4));
        sol.add(durumEtiketi);

        JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        sag.setOpaque(false);
        sag.add(baglantiBilgiEtiketi);
        sag.add(cikisButonu);

        ust.add(sol, BorderLayout.WEST);
        ust.add(sag, BorderLayout.EAST);
        return ust;
    }

    private JPanel olusturOrtaPanel() {
        JSplitPane anaBolme = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                olusturKullaniciPaneli(),
                olusturIcPanel());
        anaBolme.setDividerLocation(220);
        anaBolme.setDividerSize(4);
        anaBolme.setBorder(null);
        anaBolme.setContinuousLayout(true);
        anaBolme.setBackground(RENK_SINIR);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(RENK_ARKA_PLAN);
        panel.add(anaBolme);
        return panel;
    }

    private JPanel olusturKullaniciPaneli() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(RENK_PANEL);
        panel.setBorder(new EmptyBorder(14, 14, 14, 8));
        panel.setPreferredSize(new Dimension(220, 0));

        JLabel baslik = new JLabel("Cevrimici Kullanici");
        baslik.setFont(FONT_ALT);
        baslik.setForeground(RENK_METIN);

        JScrollPane scroll = new JScrollPane(cevrimiciListesi);
        scroll.setBorder(new LineBorder(RENK_SINIR));
        ozelScrollBar(scroll);

        panel.add(baslik, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel olusturIcPanel() {
        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                olusturSohbetPaneli(),
                olusturLogPaneli());
        split.setDividerLocation(760);
        split.setDividerSize(4);
        split.setBorder(null);
        split.setContinuousLayout(true);
        split.setBackground(RENK_SINIR);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(RENK_ARKA_PLAN);
        panel.add(split);
        return panel;
    }

    private JPanel olusturSohbetPaneli() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(RENK_PANEL);
        panel.setBorder(new EmptyBorder(14, 8, 10, 8));

        JLabel baslik = new JLabel("Sohbet");
        baslik.setFont(FONT_ALT);
        baslik.setForeground(RENK_METIN);

        JScrollPane scroll = new JScrollPane(sohbetAlani);
        scroll.setBorder(new LineBorder(RENK_SINIR));
        ozelScrollBar(scroll);

        JPanel mesajSatiri = new JPanel(new BorderLayout(8, 0));
        mesajSatiri.setOpaque(false);
        mesajSatiri.setBorder(new EmptyBorder(6, 0, 0, 0));
        mesajSatiri.add(mesajAlani, BorderLayout.CENTER);
        mesajSatiri.add(gonderiButonu, BorderLayout.EAST);

        JPanel dosyaSatiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dosyaSatiri.setOpaque(false);
        dosyaSatiri.setBorder(new EmptyBorder(4, 0, 0, 0));
        dosyaSatiri.add(dosyaSecButonu);
        dosyaSatiri.add(seciliDosyaEtiketi);
        dosyaSatiri.add(aliciEtiketi);
        dosyaSatiri.add(dosyaGonderButonu);

        JPanel alt = new JPanel(new BorderLayout());
        alt.setOpaque(false);
        alt.add(mesajSatiri, BorderLayout.CENTER);
        alt.add(dosyaSatiri, BorderLayout.SOUTH);

        panel.add(baslik, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(alt, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel olusturLogPaneli() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(RENK_PANEL);
        panel.setBorder(new EmptyBorder(14, 8, 10, 14));
        panel.setPreferredSize(new Dimension(300, 0));

        JPanel baslikPaneli = new JPanel(new BorderLayout());
        baslikPaneli.setOpaque(false);
        baslikPaneli.setBorder(new EmptyBorder(0, 0, 6, 0));

        JLabel baslik = new JLabel("Gunluk");
        baslik.setFont(FONT_ALT);
        baslik.setForeground(RENK_METIN);

        JButton temizle = new JButton("Temizle");
        stilIkinci(temizle);
        temizle.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    logDoc.remove(0, logDoc.getLength());
                } catch (BadLocationException ignored) {
                }
            }
        });

        baslikPaneli.add(baslik, BorderLayout.WEST);
        baslikPaneli.add(temizle, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(logAlani);
        scroll.setBorder(new LineBorder(RENK_SINIR));
        ozelScrollBar(scroll);

        panel.add(baslikPaneli, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel olusturAltCubugu() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 6));
        panel.setBackground(RENK_PANEL_KOYU);
        panel.setBorder(new MatteBorder(1, 0, 0, 0, RENK_SINIR));

        JLabel versiyon = new JLabel("Nova-Connect v1.0");
        versiyon.setFont(FONT_KUCUK);
        versiyon.setForeground(RENK_SOLUK);

        altDurumEtiketi.setFont(FONT_KUCUK);
        altDurumEtiketi.setForeground(RENK_SOLUK);

        panel.add(versiyon);
        panel.add(altDurumEtiketi);
        return panel;
    }

    private JPanel formAlani(String etiket, JComponent alan) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);

        JLabel lbl = new JLabel(etiket);
        lbl.setFont(FONT_ALT);
        lbl.setForeground(RENK_METIN);

        panel.add(lbl, BorderLayout.NORTH);
        panel.add(alan, BorderLayout.CENTER);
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
        ikon.setBorder(new CompoundBorder(
                new LineBorder(RENK_SINIR, 1, true),
                new EmptyBorder(4, 4, 4, 4)));
        return ikon;
    }

    private void ayarlaLoginBoyutu(JComponent bilesen) {
        Dimension boyut = new Dimension(250, 40);
        bilesen.setPreferredSize(boyut);
        bilesen.setMinimumSize(boyut);
        bilesen.setMaximumSize(boyut);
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
        String[] yollar = {anaYol, alternatifYol};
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
        baslikEtiketi.setFont(FONT_BASLIK);
        baslikEtiketi.setForeground(RENK_METIN);

        durumEtiketi.setFont(FONT_KUCUK);
        durumEtiketi.setForeground(RENK_TEHLIKE);

        baglantiBilgiEtiketi.setFont(FONT_NORMAL);
        baglantiBilgiEtiketi.setForeground(RENK_METIN);

        stilGiris(loginIpAlani);
        stilGiris(loginPortAlani);
        stilGiris(loginKullaniciAdiAlani);
        stilSifre(loginSifreAlani);
        stilVurgu(loginButonu);

        stilGiris(mesajAlani);
        stilTehlike(cikisButonu);
        stilVurgu(gonderiButonu);
        stilIkinci(dosyaSecButonu);
        stilIkinci(dosyaGonderButonu);

        seciliDosyaEtiketi.setFont(FONT_KUCUK);
        seciliDosyaEtiketi.setForeground(RENK_SOLUK);

        aliciEtiketi.setFont(FONT_KUCUK);
        aliciEtiketi.setForeground(RENK_SOLUK);
        aliciEtiketi.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        cevrimiciListesi.setBackground(RENK_GIRIS);
        cevrimiciListesi.setForeground(RENK_METIN);
        cevrimiciListesi.setFont(FONT_NORMAL);
        cevrimiciListesi.setFixedCellHeight(44);
        cevrimiciListesi.setSelectionBackground(RENK_VURGU);
        cevrimiciListesi.setCellRenderer(new KullaniciRenderer());

        sohbetAlani.setBackground(RENK_GIRIS);
        sohbetAlani.setForeground(RENK_METIN);
        sohbetAlani.setFont(FONT_NORMAL);
        sohbetAlani.setBorder(new EmptyBorder(10, 10, 10, 10));

        logAlani.setBackground(RENK_GIRIS);
        logAlani.setForeground(RENK_METIN);
        logAlani.setFont(FONT_MONO);
        logAlani.setBorder(new EmptyBorder(8, 10, 8, 10));

        stilEkle(logDoc, "zaman", RENK_SOLUK, false);
        stilEkle(logDoc, "bilgi", RENK_METIN, false);
        stilEkle(logDoc, "basari", RENK_BASARI, false);
        stilEkle(logDoc, "tehlike", RENK_TEHLIKE, false);

        stilEkle(sohbetDoc, "balon_kendim", new Color(0xB0, 0xAA, 0xFF), false);
        stilEkle(sohbetDoc, "balon_diger", RENK_METIN, false);
        stilEkle(sohbetDoc, "sistem_mesaj", RENK_SOLUK, true);
        stilEkle(sohbetDoc, "dosya_mesaj", new Color(0x5D, 0xAD, 0xE8), false);
    }

    private void initEvents() {
        loginButonu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                girisIslemi();
            }
        });
        loginSifreAlani.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                girisIslemi();
            }
        });
        loginPortAlani.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                girisIslemi();
            }
        });

        cikisButonu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cikisIslem();
            }
        });
        gonderiButonu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                mesajGonderIslem();
            }
        });
        mesajAlani.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                mesajGonderIslem();
            }
        });
        dosyaSecButonu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dosyaSecIslem();
            }
        });
        dosyaGonderButonu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dosyaGonderIslem();
            }
        });

        cevrimiciListesi.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                String hedef = cevrimiciListesi.getSelectedValue();
                if (hedef == null) {
                    return;
                }

                if (hedef.equals(seciliAlici)) {
                    seciliAlici = null;
                    cevrimiciListesi.clearSelection();
                    aliciEtiketi.setText("Alici: [Herkes]");
                    aliciEtiketi.setForeground(RENK_SOLUK);
                } else {
                    seciliAlici = hedef;
                    aliciEtiketi.setText("Alici: " + hedef + "  x");
                    aliciEtiketi.setForeground(RENK_VURGU);
                    if (e.getClickCount() == 2) {
                        mesajAlani.setText("@" + hedef + " ");
                        mesajAlani.requestFocus();
                    }
                }
            }
        });

        aliciEtiketi.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (seciliAlici != null) {
                    seciliAlici = null;
                    cevrimiciListesi.clearSelection();
                    aliciEtiketi.setText("Alici: [Herkes]");
                    aliciEtiketi.setForeground(RENK_SOLUK);
                }
            }
        });

        cevrimiciListesi.addListSelectionListener(new javax.swing.event.ListSelectionListener() {
            @Override
            public void valueChanged(javax.swing.event.ListSelectionEvent e) {
                if (!e.getValueIsAdjusting() && cevrimiciListesi.isSelectionEmpty() && seciliAlici != null) {
                    seciliAlici = null;
                    aliciEtiketi.setText("Alici: [Herkes]");
                    aliciEtiketi.setForeground(RENK_SOLUK);
                }
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (bagliMi) {
                    int secim = JOptionPane.showConfirmDialog(
                            ClientSwing.this,
                            "Baglanti kesilecek. Cikmak istiyor musunuz?",
                            "Cikis",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE);
                    if (secim != JOptionPane.YES_OPTION) {
                        return;
                    }
                }
                if (istemci != null) {
                    istemci.baglantiKes();
                }
                System.exit(0);
            }
        });
    }

    private void girisIslemi() {
        String ip = loginIpAlani.getText().trim();
        String portMetni = loginPortAlani.getText().trim();
        String kullaniciAdi = loginKullaniciAdiAlani.getText().trim();
        String sifre = new String(loginSifreAlani.getPassword());

        if (ip.isEmpty() || portMetni.isEmpty() || kullaniciAdi.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "IP, port ve kullanici adi bos olamaz.",
                    "Eksik Bilgi",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!CLIENT_SIFRESI.equals(sifre)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Sifre yanlis.",
                    "Giris Basarisiz",
                    JOptionPane.ERROR_MESSAGE);
            loginSifreAlani.selectAll();
            loginSifreAlani.requestFocus();
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portMetni);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Port gecerli bir sayi olmali.",
                    "Hata",
                    JOptionPane.WARNING_MESSAGE);
            loginPortAlani.requestFocus();
            return;
        }

        aktifIp = ip;
        aktifPort = port;
        aktifKullaniciAdi = kullaniciAdi;
        girisOnaylandiMi = true;

        loginKullaniciAdiAlani.setEditable(false);
        loginKullaniciAdiAlani.setEnabled(false);
        baglantiBilgiEtiketi.setText("Hesap: " + aktifKullaniciAdi + " | Sunucu: " + aktifIp + ":" + aktifPort);
        kartGoster(CARD_CHAT);
        baglantiBilesenleriniAyarla(false);
        altDurumGuncelle("Baglanti kuruluyor...");
        logEkle("[OTURUM]", kullaniciAdi + " icin giris onaylandi.", "basari");

        if (istemci != null) {
            istemci.baglan(ip, port, kullaniciAdi);
        }
    }

    private void cikisIslem() {
        if (istemci != null && (bagliMi || girisOnaylandiMi)) {
            istemci.baglantiKes();
        }
        girisEkraninaDon("Oturum kapatildi.");
    }

    private void mesajGonderIslem() {
        String metin = mesajAlani.getText().trim();
        if (metin.isEmpty()) {
            return;
        }
        if (istemci != null) {
            istemci.mesajGonder(metin);
        }
        mesajAlani.setText("");
    }

    private void dosyaSecIslem() {
        JFileChooser secici = new JFileChooser();
        secici.setDialogTitle("Paylasmak istediginiz dosyayi secin");
        if (secici.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            seciliDosyaYolu = secici.getSelectedFile().getAbsolutePath();
            String ad = secici.getSelectedFile().getName();
            if (ad.length() > 30) {
                seciliDosyaEtiketi.setText(ad.substring(0, 27) + "...");
            } else {
                seciliDosyaEtiketi.setText(ad);
            }
            seciliDosyaEtiketi.setForeground(RENK_BASARI);
            dosyaGonderButonu.setEnabled(bagliMi);
        }
    }

    private void dosyaGonderIslem() {
        if (seciliDosyaYolu == null || istemci == null) {
            return;
        }
        istemci.dosyaGonder(seciliDosyaYolu, seciliAlici);
        seciliDosyaYolu = null;
        seciliDosyaEtiketi.setText("Dosya secilmedi");
        seciliDosyaEtiketi.setForeground(RENK_SOLUK);
        dosyaGonderButonu.setEnabled(false);
    }

    private void kartGoster(String kart) {
        kartYerlesimi.show(kartPaneli, kart);
    }

    private void girisEkraninaDon(String altMesaj) {
        bagliMi = false;
        girisOnaylandiMi = false;
        aktifKullaniciAdi = "";
        aktifIp = "";
        aktifPort = -1;
        seciliAlici = null;
        seciliDosyaYolu = null;

        loginSifreAlani.setText("");
        loginKullaniciAdiAlani.setEnabled(true);
        loginKullaniciAdiAlani.setEditable(true);

        cevrimiciListeModeli.clear();
        cevrimiciListesi.clearSelection();
        mesajAlani.setText("");
        seciliDosyaEtiketi.setText("Dosya secilmedi");
        seciliDosyaEtiketi.setForeground(RENK_SOLUK);
        aliciEtiketi.setText("Alici: [Herkes]");
        aliciEtiketi.setForeground(RENK_SOLUK);
        durumEtiketi.setForeground(RENK_TEHLIKE);
        durumEtiketi.setText("Bagli Degil");
        baglantiBilgiEtiketi.setText("Hesap: - | Sunucu: -");
        baglantiBilesenleriniAyarla(false);
        kartGoster(CARD_LOGIN);
        altDurumGuncelle(altMesaj);
    }

    private void baglantiBilesenleriniAyarla(boolean baglandiMi) {
        mesajAlani.setEnabled(baglandiMi);
        gonderiButonu.setEnabled(baglandiMi);
        dosyaSecButonu.setEnabled(baglandiMi);
        dosyaGonderButonu.setEnabled(baglandiMi && seciliDosyaYolu != null);
        cikisButonu.setEnabled(girisOnaylandiMi);
    }

    public void sohbeteMesajEkle(String mesaj, String stilAdi) {
        try {
            String zaman = "[" + new SimpleDateFormat("HH:mm").format(new Date()) + "]  ";
            sohbetDoc.insertString(sohbetDoc.getLength(), zaman + mesaj + "\n\n", sohbetDoc.getStyle(stilAdi));
            sohbetAlani.setCaretPosition(sohbetDoc.getLength());
        } catch (BadLocationException ignored) {
        }
    }

    public void logEkle(String etiket, String mesaj, String stil) {
        try {
            String zaman = "[" + new SimpleDateFormat("HH:mm:ss").format(new Date()) + "] ";
            logDoc.insertString(logDoc.getLength(), zaman, logDoc.getStyle("zaman"));
            logDoc.insertString(logDoc.getLength(), etiket + " ", logDoc.getStyle(stil));
            logDoc.insertString(logDoc.getLength(), mesaj + "\n", logDoc.getStyle("bilgi"));
            logAlani.setCaretPosition(logDoc.getLength());
        } catch (BadLocationException ignored) {
        }
    }

    public void cevrimiciListesiniGuncelle(List<String> adlar) {
        cevrimiciListeModeli.clear();
        for (String ad : adlar) {
            cevrimiciListeModeli.addElement(ad);
        }
        if (seciliAlici != null && !adlar.contains(seciliAlici)) {
            seciliAlici = null;
            cevrimiciListesi.clearSelection();
            aliciEtiketi.setText("Alici: [Herkes]");
            aliciEtiketi.setForeground(RENK_SOLUK);
        }
    }

    public void durumuGuncelle(boolean baglandiMi, String kullaniciAdi, String ip, int port) {
        bagliMi = baglandiMi;
        baglantiBilesenleriniAyarla(baglandiMi);
        if (baglandiMi) {
            aktifKullaniciAdi = kullaniciAdi;
            aktifIp = ip;
            aktifPort = port;
            durumEtiketi.setForeground(RENK_BASARI);
            durumEtiketi.setText("Baglandi");
            baglantiBilgiEtiketi.setText("Hesap: " + kullaniciAdi + " | Sunucu: " + ip + ":" + port);
        } else {
            durumEtiketi.setForeground(RENK_TEHLIKE);
            durumEtiketi.setText("Bagli Degil");
            cevrimiciListeModeli.clear();
            dosyaGonderButonu.setEnabled(false);
        }
    }

    public void baglantiBasarisiz(String hataMesaji) {
        JOptionPane.showMessageDialog(this, hataMesaji, "Baglanti Hatasi", JOptionPane.ERROR_MESSAGE);
        girisEkraninaDon("Baglanti kurulamadigi icin giris ekranina donuldu.");
        loginPortAlani.requestFocus();
    }

    public void altDurumGuncelle(String mesaj) {
        altDurumEtiketi.setText(mesaj);
    }

    private void stilEkle(StyledDocument doc, String ad, Color renk, boolean italik) {
        Style stil = doc.addStyle(ad, null);
        StyleConstants.setForeground(stil, renk);
        StyleConstants.setItalic(stil, italik);
        StyleConstants.setFontFamily(stil, "Segoe UI");
        StyleConstants.setFontSize(stil, 13);
    }

    private void stilGiris(JTextField alan) {
        alan.setFont(FONT_NORMAL);
        alan.setBackground(RENK_GIRIS);
        alan.setForeground(RENK_METIN);
        alan.setCaretColor(RENK_VURGU);
        alan.setBorder(new CompoundBorder(
                new LineBorder(RENK_SINIR, 1, true),
                new EmptyBorder(8, 10, 8, 10)));
        alan.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                alan.setBorder(new CompoundBorder(
                        new LineBorder(RENK_VURGU, 1, true),
                        new EmptyBorder(8, 10, 8, 10)));
            }

            @Override
            public void focusLost(FocusEvent e) {
                alan.setBorder(new CompoundBorder(
                        new LineBorder(RENK_SINIR, 1, true),
                        new EmptyBorder(8, 10, 8, 10)));
            }
        });
    }

    private void stilSifre(JPasswordField alan) {
        alan.setFont(FONT_NORMAL);
        alan.setBackground(RENK_GIRIS);
        alan.setForeground(RENK_METIN);
        alan.setCaretColor(RENK_VURGU);
        alan.setBorder(new CompoundBorder(
                new LineBorder(RENK_SINIR, 1, true),
                new EmptyBorder(8, 10, 8, 10)));
    }

    private void stilVurgu(JButton buton) {
        buton.setFont(FONT_BUTON);
        buton.setBackground(RENK_VURGU);
        buton.setForeground(Color.WHITE);
        buton.setFocusPainted(false);
        buton.setBorderPainted(false);
        buton.setOpaque(true);
        buton.setBorder(new EmptyBorder(10, 18, 10, 18));
        buton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void stilTehlike(JButton buton) {
        stilVurgu(buton);
        buton.setBackground(RENK_TEHLIKE);
    }

    private void stilIkinci(JButton buton) {
        buton.setFont(FONT_KUCUK);
        buton.setBackground(RENK_PANEL_KOYU);
        buton.setForeground(RENK_SOLUK);
        buton.setFocusPainted(false);
        buton.setBorderPainted(false);
        buton.setOpaque(true);
        buton.setBorder(new EmptyBorder(6, 12, 6, 12));
        buton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void ozelScrollBar(JScrollPane scroll) {
        scroll.setBackground(RENK_GIRIS);
        scroll.getViewport().setBackground(RENK_GIRIS);
        scroll.getVerticalScrollBar().setUI(new KoyuScrollBarUI());
        scroll.getHorizontalScrollBar().setUI(new KoyuScrollBarUI());
    }

    private static char ilkHarf(String ad) {
        if (ad == null || ad.trim().isEmpty()) {
            return '?';
        }
        return Character.toUpperCase(ad.trim().charAt(0));
    }

    private static Color avatarRengi(String ad) {
        Color[] palet = {
                new Color(0x6C, 0x63, 0xFF),
                new Color(0x2E, 0xCC, 0x71),
                new Color(0x5D, 0xAD, 0xE8),
                new Color(0xF5, 0xB0, 0x41)
        };
        int deger;
        if (ad == null) {
            deger = 0;
        } else {
            deger = ad.toLowerCase().hashCode();
        }
        return palet[Math.abs(deger) % palet.length];
    }

    private class KullaniciRenderer implements ListCellRenderer<String> {
        @Override
        public Component getListCellRendererComponent(JList<? extends String> liste, String deger,
                                                      int index, boolean secili, boolean odakli) {
            JPanel panel = new JPanel(new BorderLayout(10, 0));
            panel.setOpaque(true);
            panel.setBorder(new EmptyBorder(6, 10, 6, 10));

            JLabel avatar = new JLabel("[ " + ilkHarf(deger) + " ]", SwingConstants.CENTER);
            avatar.setFont(FONT_ALT);
            avatar.setOpaque(true);
            avatar.setForeground(Color.WHITE);
            if (secili) {
                avatar.setBackground(RENK_PANEL_KOYU);
            } else {
                avatar.setBackground(avatarRengi(deger));
            }
            avatar.setBorder(new EmptyBorder(6, 8, 6, 8));

            JLabel ad = new JLabel(deger);
            ad.setFont(FONT_NORMAL);
            ad.setForeground(RENK_METIN);

            panel.add(avatar, BorderLayout.WEST);
            panel.add(ad, BorderLayout.CENTER);

            if (secili) {
                panel.setBackground(RENK_VURGU);
                ad.setForeground(Color.WHITE);
            } else {
                if (index % 2 == 0) {
                    panel.setBackground(RENK_GIRIS);
                } else {
                    panel.setBackground(RENK_PANEL_KOYU);
                }
            }
            return panel;
        }
    }

    private static class KoyuScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(0x6C, 0x63, 0xFF, 160);
            trackColor = new Color(0x1A, 0x1E, 0x2E);
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return bosButon();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return bosButon();
        }

        private JButton bosButon() {
            JButton buton = new JButton();
            buton.setPreferredSize(new Dimension(0, 0));
            return buton;
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(thumbColor);
            g2.fill(new RoundRectangle2D.Float(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8));
            g2.dispose();
        }
    }
}
