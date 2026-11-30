# 📚 DataWatchers — Detaylı Mimari, Kod ve Geliştirme Notları

Bu doküman, projede geliştirilen tüm sınıfların, dosyaların ve arayüzlerin **ne amaçla**, **hangi mantıkla** ve **neden bu şekilde** yazıldığını adım adım açıklamaktadır.

---

## 📑 İçindekiler
1. [Projenin Genel Mimarisi](#1-projenin-genel-mimarisi)
2. [Veri Yapısı Katmanı: `veri/HashTable.java`](#2-veri-yapisi-katmani-veri-hashtablejava)
3. [Dosya Yönetimi (Kalıcılık): `veri/DosyaYoneticisi.java`](#3-dosya-yonetimi-kalicilik-veri-dosyayoneticisijava)
4. [Konsol Arayüz Katmanı: `main/Renk.java`, `Menu.java`, `Main.java`](#4-konsol-arayuz-katmani-main-renkjava-menvojava-mainjava)
5. [Dahili Web Sunucusu: `web/Sunucu.java`](#5-dahili-web-sunucusu-web-sunucvojava)
6. [Modern Web Arayüzü: `web/index.html`](#6-modern-web-arayuzu-web-indexhtml)
7. [Veri Seti: `data/urunler.csv` & `data/depolar.csv`](#7-veri-seti-data-urunlercsv--data-depolarcsv)
8. [Sıkça Sorulabilecek Sorular ve Jüri/Hoca Savunma Rehberi](#8-sikca-sorulabilecek-sorular-ve-jurihoca-savunma-rehberi)

---

## 1. Projenin Genel Mimarisi

Sistem 3 temel katmandan (Layered Architecture) oluşmaktadır:

```
┌────────────────────────────────────────────────────────┐
│                     KULLANICI ARAYÜZÜ                  │
│   [Konsol Arayüzü: Menu.java]    [Web Arayüzü: index.html]
└───────────────────────────┬────────────────────────────┘
                            │
┌───────────────────────────▼────────────────────────────┐
│                  İŞ VE SERVİS KATMANI                  │
│    [Sunucu.java (REST API)]     [Main.java / Menu.java]│
└───────────────────────────┬────────────────────────────┘
                            │
┌───────────────────────────▼────────────────────────────┐
│                    VERİ VE MODEL KATMANI               │
│   - HashTable.java (O(1) Özel Hash Tablosu)            │
│   - Urun.java, Depo.java, StokHareketi.java            │
│   - DosyaYoneticisi.java (CSV Okuma/Yazma)             │
│   - data/urunler.csv, depolar.csv, stok_hareketleri.csv│
└────────────────────────────────────────────────────────┘
```

---

## 2. Veri Yapısı Katmanı: `veri/HashTable.java`

### 🎯 Neden Yazıldı?
* **Problem:** Bir depoda binlerce ürün olduğunda, bir ürünü `id` numarasına göre dizi (`Array`) veya bağlı liste (`LinkedList`) içinde aramak her seferinde tüm elemanları tek tek gezmeyi gerektirir. Bu durum **O(n)** zaman karmaşıklığı yaratır ve sistem büyüdükçe yavaşlar.
* **Çözüm:** Ürünlere `urunId` anahtarı üzerinden ortalama **O(1)** zamanda (tek işlemde) doğrudan erişebilmek için özel bir **Hash Table** yazılmıştır.
* **Kural Uyumu:** Java'nın hazır `java.util.HashMap` kütüphanesi **kullanılmamış**, veri yapısı sıfırdan diziler ve düğümler kullanılarak inşa edilmiştir.

### ⚙️ Nasıl Çalışıyor? (Teknik Detaylar)

1. **İç Düğüm Sınıfı (`Entry`):**
   * Tablodaki her bir hücreyi (veya zincirin halkasını) temsil eder.
   * `int anahtar` (urunId), `Urun deger` (ürün nesnesi) ve `Entry sonraki` (aynı slota düşen sonraki düğüm) tutar.

2. **Hash Fonksiyonu (`hashIndex`):**
   ```java
   private int hashIndex(int urunId) {
       return Math.abs(urunId) % kapasite;
   }
   ```
   * Verilen ürün ID'sini tablo kapasitesine bölerek kalanını (mod) alır. Çıkan tamsayı (0 ile kapasite-1 arası), ürünün hangi kutuya konulacağını belirler.

3. **Çakışma Çözümü (Collision Resolution — Separate Chaining):**
   * İki farklı ürün ID'sinin modu aynı çıkabilir (Örn: `101 % 17 = 16` ve `203 % 17 = 16`).
   * Çakışma durumunda veriler kaybolmaz; aynı indeksteki `Entry` düğümünün sonuna ya da başına bağlı liste mantığıyla zincirlenir. Başa ekleme yapıldığı için ekleme karmaşıklığı **O(1)**'dir.

4. **Yük Faktörü (Load Factor) ve Rehash:**
   * Eleman sayısı arttıkça aynı kutulara birden fazla ürün düşmeye başlar ve zincir uzar. Bu durum O(1) hızını yavaşlatır.
   * Bunu önlemek için yük faktörü eşiği `0.75` olarak belirlenmiştir.
   * `boyut / kapasite >= 0.75` olduğu anda tablo otomatik olarak **rehash** işlemine girer:
     * Kapasite yaklaşık 2 katına çıkarılır (asal sayı tercih edilir: örn. 17 → 37).
     * Eski tablodaki tüm ürünler yeni tablo boyutuna göre yeniden hash'lenip aktarılır.

5. **Sağlanan Metotlar:**
   * `ekle(int id, Urun u)`: Yeni ürün ekler veya aynı ID varsa günceller.
   * `bul(int id)`: ID ile O(1) sürede aranan ürünü getirir (yoksa `null`).
   * `sil(int id)`: ID ile ürünü zincirden koparıp siler ve silinen ürünü döner.
   * `icerir(int id)`: Ürünün varlığını kontrol eder (`true/false`).
   * `hepsiniAl()`: Listedeki tüm ürünleri `List<Urun>` olarak döner.
   * `boyut()`, `bosmu()`, `temizle()`, `yazdir()`.

---

## 3. Dosya Yönetimi (Kalıcılık): `veri/DosyaYoneticisi.java`

### 🎯 Neden Yazıldı?
* Bir konsol veya web uygulaması kapatıldığında RAM'deki (bellekteki) tüm değişkenler sıfırlanır.
* Verilerin kalıcı olması (persistence) için harici bir veritabanı (MySQL/PostgreSQL) kurulmadan, hafif ve taşınabilir olan **CSV formatında** dosya I/O katmanı yazılmıştır.

### ⚙️ Nasıl Çalışıyor?
* Standart Java I/O paketleri (`BufferedReader`, `BufferedWriter`, `StandardCharsets.UTF_8`) kullanıldı.
* `urunleriYukle("data/urunler.csv")`: CSV'yi satır satır okur, başlık satırını atlar, `Urun.fromCSV()` ile nesnelere dönüştürüp liste olarak döndürür.
* `urunleriKaydet(liste, "data/urunler.csv")`: Hash Table'daki güncel ürün listesini CSV formatında dosyaya yazar.
* Aynı şekilde depolar için `depolariYukle` / `depolariKaydet` ve hareketler için `hareketleriYukle` / `hareketleriKaydet` fonksiyonları mevcuttur.
* Klasör yoksa otomatik oluşturan (`mkdirs()`) koruma mekanizmasına sahiptir.

---

## 4. Konsol Arayüz Katmanı: `main/Renk.java`, `Menu.java`, `Main.java`

### 🎯 Neden Yazıldı?
* Proje gereksiniminde konsol tabanlı bir menü istenmektedir.
* Ancak sıradan, renksiz `1-2-3-4` menüleri yerine, **gözü yormayan, estetik, tablolu, kutulu ve renkli** bir CLI (Command Line Interface) geliştirmek hedeflenmiştir.

### ⚙️ Dosyaların İşlevleri:

1. **`main/Renk.java`:**
   * Konsolda renkli çıktılar üretebilmek için ANSI kaçış kodlarını (`\u001B[32m` vb.) sabit değişkenler olarak tutar.
   * Yeşil (başarı), Kırmızı (hata), Sarı (kritik stok), Cyan (başlıklar) ve Sıfırlama sabitlerini barındırır.

2. **`main/Menu.java`:**
   * **Canlı Durum Başlığı:** Menünün en üstünde anlık olarak kaç depo, kaç ürün ve kaç kritik stok olduğunu hesaplayıp gösterir.
   * **Unicode Kutu ve Tablo Çizimi:** Tablolar `┌─┬─┐`, `│`, `└─┴─┘` karakterleriyle düzgün hizalanmış sütunlar halinde konsola basılır.
   * **Alt Menüler:**
     1. Ürün İşlemleri (Ekle, Sil, Güncelle, Listele, Hash Table ile Hızlı Arama)
     2. Stok Hareketleri (Stok Girişi, Stok Çıkışı, Depolar Arası Transfer, Geçmiş Loglar)
     3. Depo Yönetimi (Depo Ekle, Listele, Depo Bazlı Ürünleri İncele)
     4. Arama & Sıralama (ID ile Arama, Ada Göre Arama, Fiyata Göre Artan/Azalan Sıralama, Kategori Filtreleme)
     5. Raporlar (Kritik Stok Raporu, Depo Doluluk Oranları, Toplam Stok Değeri)
     6. 🌐 Web Arayüzünü Başlatma (Tarayıcıda otomatik açma)
   * **Girdi Güvenliği (`intOku`, `doubleOku`, `stringOku`):**
     * Kullanıcı yanlışlıkla sayı yerine harf girerse veya boş bırakırsa program çökmez; hata mesajı verip tekrar girmesini ister (`try-catch NumberFormatException`).

3. **`main/Main.java`:**
   * Uygulamanın giriş noktasıdır. UTF-8 konsol ayarını yapar ve `new Menu().calistir()` çağrısını başlatır.

---

## 5. Dahili Web Sunucusu: `web/Sunucu.java`

### 🎯 Neden Yazıldı?
* Konsol arayüzünün yanında projeyi **modern bir web tarayıcısında (Chrome, Edge vb.) görsel olarak çalıştırmak** için geliştirilmiştir.
* Projeye Spring Boot, Tomcat, Node.js gibi ağır ve ders kapsamı dışı harici kütüphaneler eklemek **yerine**, Java'nın standart kütüphanesinde yer alan **`com.sun.net.httpserver.HttpServer`** kullanılmıştır.
* Böylece proje **sıfır harici bağımlılıkla (zero-dependency)** saf Java 17+ ile çalışır.

### ⚙️ Nasıl Çalışıyor? (REST API Mimarisi)
Sunucu `localhost:8080` portunu dinler ve şu uç noktalara (endpoints) hizmet verir:

| HTTP Metodu | URL Yolu | Ne İşe Yarar? |
|---|---|---|
| `GET` | `/` veya `/index.html` | `web/index.html` dosyasını tarayıcıya HTML olarak gönderir. |
| `GET` | `/api/durum` | Toplam ürün, toplam stok, envanter tutarı ve kritik sayısını JSON olarak döner. |
| `GET` | `/api/urunler` | Hash Table'daki tüm ürünleri JSON dizisi olarak döner. |
| `POST` | `/api/urunler` | Tarayıcıdan gelen ürün verisini alır, `HashTable.ekle()` yapar ve CSV'ye kaydeder. |
| `DELETE`| `/api/urunler?id=X` | ID'si verilen ürünü `HashTable.sil()` ile tablodan ve CSV'den siler. |
| `GET, POST`| `/api/depolar` | Depoları listeler veya yeni depo ekler. |
| `POST` | `/api/stok-hareketi` | Stok giriş/çıkış/transfer hareketini işler, ürünü günceller ve log CSV'sine yazar. |
| `GET` | `/api/hareketler` | Tüm stok hareket geçmişini JSON olarak döner. |

* **Harici JSON Kütüphanesiz Çözüm:** JSON dönüştürme ve ayrıştırma işlemleri için `Gson` ya da `Jackson` gibi dış paketler yerine, hafif ve özel string işleme metotları (`jsonNesnesiParcala`, `urunToJson`) yazılmıştır.

---

## 6. Modern Web Arayüzü: `web/index.html`

### 🎯 Neden Yazıldı?
* Kullanıcının veya ders jürisinin projeyi tek tıkla görsel bir kontrol panelinde (Dashboard) deneyimlemesini sağlar.
* Kullanıcının talebi doğrultusunda **Yumuşak Pastel Medikal & Ecza Deposu (Soft Healthcare)** renk paleti ile tasarlanmıştır.

### ⚙️ Tasarım ve Arayüz Özellikleri:
1. **Renk Paleti (Soft Pastel & Ferah):**
   * Zemin: Ferah, gözü dinlendiren açık gri-mavi doku (`#f8fafc`).
   * Kartlar: Beyaz gölgeli yumuşak paneller (`#ffffff`).
   * Vurgu Renkleri: Okaliptüs/nane yeşili (`#10b981`, `#0d9488`), pastel gül pembesi (`#e11d48`, `#fff1f2` - kritik uyarılar için), pastel gök mavisi (`#0284c7`).
2. **Tek Sayfa Uygulama (SPA — Single Page Application):**
   * Sayfa yenilenmeden sekmeler arası (`Gösterge Paneli`, `İlaç & Medikal Ürünler`, `Mal Kabul & Sevk`, `Ecza Depoları`, `Hareket Defteri`) anında geçiş yapılır.
3. **Canlı Arama ve Çoklu Filtre:**
   * Arama kutusuna bir harf yazıldığı an JavaScript tabloyu canlı filtreler.
   * Kategori ve depo filtreleriyle eşzamanlı çalışır.
4. **Modal Pencereler:**
   * "Yeni Ürün Ekle" ve "Düzenle" butonları sayfa üzerinde şık açılır pencereler (modal) açar.
   * Form gönderildiğinde arka plandaki `Sunucu.java`'ya `fetch()` isteği atar, Hash Table güncellenir ve CSV'ye kaydedilir.
5. **Duyarlı (Responsive):**
   * Masaüstü, tablet ve mobil ekran boyutlarına tam uyumludur.

---

## 7. Veri Seti: `data/urunler.csv` & `data/depolar.csv`

Kullanıcının projeye koyduğu orijinal veri seti korunmuştur ve tüm sistem (konsol + web) doğrudan bu verilerle beslenmektedir:

### 📦 `data/urunler.csv`
| ID | Ürün Adı | Kategori | Fiyat (₺) | Stok | Kritik Eşik | Depo ID | Durum |
|---|---|---|---|---|---|---|---|
| **101** | Laptop | Elektronik | 25.000,00 | 15 | 5 | 1 | ✓ Yeterli |
| **102** | Kablosuz Mouse | Elektronik | 450,00 | 3 | 10 | 1 | ⚠ **Kritik** (3 ≤ 10) |
| **103** | Mekanik Klavye | Elektronik | 1.200,00 | 20 | 5 | 2 | ✓ Yeterli |
| **104** | Calisma Masasi | Mobilya | 3.500,00 | 8 | 2 | 2 | ✓ Yeterli |
| **105** | Ofis Sandalyesi | Mobilya | 2.100,00 | 1 | 4 | 3 | ⚠ **Kritik** (1 ≤ 4) |

* **Toplam Ürün:** 5 çeşit
* **Toplam Stok Adedi:** 15 + 3 + 20 + 8 + 1 = **47 adet**
* **Toplam Finansal Değer:** 15×25000 + 3×450 + 20×1200 + 8×3500 + 1×2100 = **430.450,00 ₺**
* **Kritik Stok Sayısı:** **2 ürün** (Mouse ve Sandalye)

### 🏬 `data/depolar.csv`
| ID | Depo Adı | Kapasite | Konum |
|---|---|---|---|
| **1** | Merkez Depo | 1000 | Istanbul |
| **2** | Ege Deposu | 500 | Izmir |
| **3** | Anadolu Deposu | 750 | Ankara |

---

## 8. Sıkça Sorulabilecek Sorular ve Jüri/Hoca Savunma Rehberi

### Soru 1: "Neden Hash Table kullandınız? ArrayList veya LinkedList yetmez miydi?"
> **Cevap:** ArrayList veya LinkedList'te bir ürünü ID'sine göre bulmak için tüm listeyi baştan sona taramak gerekir, bu da **O(n)** maliyet doğurur. Hash Table kullandığımızda ürünün ID'si doğrudan hash fonksiyonuna girer ve slot indeksi hesaplanır; böylece arama, ekleme ve silme işlemleri ortalama **O(1)** zamanda (tek adımda) gerçekleşir.

### Soru 2: "Çakışma (Collision) olursa Hash Table bunu nasıl çözüyor?"
> **Cevap:** **Separate Chaining (Ayrı Zincirleme)** yöntemiyle çözüyoruz. Hash tablomuzun her bir indeksi bir bağlı liste başıdır. İki ürünün hash değeri aynı kutuya denk gelirse, yeni ürün o kutunun bağlı listesine O(1) sürede başa eklenir.

### Soru 3: "Tablo dolarsa performans düşmez mi?"
> **Cevap:** Düşmez, çünkü kodumuzda **Rehash** mekanizması bulunmaktadır. Yük faktörü (eleman sayısı / kapasite) `0.75` değerini aştığında tablo kapasitesi otomatik olarak yaklaşık iki katı büyüklükteki bir sonraki asal sayıya çıkarılır ve tüm elemanlar yeni tabloya yeniden dağıtılır.

### Soru 4: "Web arayüzünü nasıl bağladınız? Spring Boot mu kullandınız?"
> **Cevap:** Hayır, dersin saf Java felsefesine sadık kalmak için hiçbir harici framework veya kütüphane kullanılmadı. Java'nın dahili `com.sun.net.httpserver.HttpServer` sınıfıyla hafif bir yerel HTTP sunucusu yazıldı. Sunucu, tarayıcıdan gelen istekleri dinleyip doğrudan kendi yazdığımız `HashTable` veri yapımız ile konuşur ve CSV dosyalarına kalıcı olarak yazar.
