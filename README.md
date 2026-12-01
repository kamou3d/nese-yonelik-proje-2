# Iris Veri Seti Üzerinde PCA ve Spring AOP ile İzleme / Performans Analizi

Bu proje, makine öğrenmesinde sıklıkla kullanılan **Iris veri seti** üzerinde **Temel Bileşenler Analizi (PCA - Principal Component Analysis)** uygulayan ve tüm veri işleme hattını **Aspect-Oriented Programming (AOP)** yaklaşımıyla (**Spring AOP + AspectJ**) izleyen, doğrulayan, loglayan, hata yönetimini merkezi olarak yürüten ve performans metriklerini toplayan bir **Java 21 / Spring Boot** uygulamasıdır.

---

## İçindekiler

1. [Projenin Amacı ve Kapsamı](#projenin-amacı-ve-kapsamı)
2. [Iris Veri Seti Hakkında](#iris-veri-seti-hakkında)
3. [PCA (Temel Bileşenler Analizi) Adımları](#pca-temel-bileşenler-analizi-adımları)
4. [AOP (Aspect-Oriented Programming) Mimarisi](#aop-aspect-oriented-programming-mimarisi)
5. [Proje Dizin Yapısı](#proje-dizin-yapısı)
6. [Kurulum ve Çalıştırma](#kurulum-ve-çalıştırma)
7. [Üretilen Çıktılar ve Grafikler](#üretilen-çıktılar-ve-grafikler)
8. [Testler](#testler)

---

## Projenin Amacı ve Kapsamı

Makine öğrenmesi veri işleme hatlarında (pipeline) iş mantığı (veri yükleme, ön işleme, PCA, görselleştirme) ile kesişen kaygılar (**cross-cutting concerns**: zaman ölçümü, veri doğrulama, loglama, hata yakalama, performans metrikleri toplama) çoğu zaman iç içe geçer ve kodun bakımını zorlaştırır.

Bu projede **Spring AOP** kullanılarak:
- İş mantığı sınıfları (`service`) yalnızca kendi sorumluluklarına odaklanır.
- Zamanlama, veri doğrulama, loglama, hata yönetimi ve performans metrikleri toplama işlemleri bağımsız **Aspect** sınıflarına ayrılır.

---

## Iris Veri Seti Hakkında

UCI Machine Learning Repository'de yer alan klasik **Iris** veri seti aşağıdaki verileri kapsar (`src/main/resources/data/iris.csv`):

- **Toplam Gözlem Sayısı:** 150 çiçek örneği
- **Sınıf Sayısı:** 3 dengeli tür (her türden 50'şer örnek):
  - `Iris-setosa` (50)
  - `Iris-versicolor` (50)
  - `Iris-virginica` (50)
- **Sayısal Öznitelikler (4 adet, santimetre cinsinden):**
  1. `sepal_length` — Çanak yaprak uzunluğu (cm)
  2. `sepal_width` — Çanak yaprak genişliği (cm)
  3. `petal_length` — Taç yaprak uzunluğu (cm)
  4. `petal_width` — Taç yaprak genişliği (cm)
- **Eksik Değer:** 0 (temiz veri seti)

---

## PCA (Temel Bileşenler Analizi) Adımları

`DataPreprocessingService` ve `PcaAnalysisService` sınıfları aracılığıyla aşağıdaki matematiksel adımlar uygulanır:

1. **Ön İşleme (Z-Score Standardizasyonu):**
   Her öznitelik $z = \frac{x - \mu}{\sigma}$ formülü ile ortalama $0$, standart sapma $1$ olacak şekilde ölçeklenir.
2. **Kovaryans Matrisi:**
   Standartlaştırılmış $150 \times 4$ matrisin $4 \times 4$ kovaryans (korelasyon) matrisi hesaplanır.
3. **Özdeğer (Eigenvalue) ve Özvektör (Eigenvector) Ayrışımı:**
   Apache Commons Math `EigenDecomposition` ile kovaryans matrisinin özdeğer ve özvektörleri bulunur.
4. **Sıralama ve Varyans Oranları:**
   Özdeğerler büyükten küçüğe sıralanır; her temel bileşenin (PC1–PC4) bireysel ve kümülatif açıklanan varyans oranları hesaplanır. Standartlaştırılmış Iris veri setinde:
   - **PC1:** ~%72.77
   - **PC2:** ~%23.03
   - **PC1 + PC2 Kümülatif:** **~%95.80** (4 boyuttan 2 boyuta indirgenirken bilginin ~%95.8'i korunur)
5. **Projeksiyon (Boyut İndirgeme):**
   İlk $k$ özvektör seçilerek $Z = X_{\text{std}} \cdot W_k$ matris çarpımı ile veriler yeni temel bileşen uzayına yansıtılır.

---

## AOP (Aspect-Oriented Programming) Mimarisi

Projede özel anotasyonlar (`@LogExecution`, `@MeasurePerformance`, `@ValidateData`, `@HandleErrors`) ile çalışan 4 ayrı **Aspect** tanımlanmıştır. Aspect'ler `@Order` ile deterministik bir sırayla çalışır:

| Sıra | Aspect Sınıfı | Anotasyon / Advice | Sorumluluk |
| :---: | :--- | :--- | :--- |
| 1 | `LoggingAspect` | `@LogExecution` (`@Before`, `@AfterReturning`, `@AfterThrowing`) | İşlem adımlarının başlangıç, parametre özeti, bitiş ve çıktı özetini loglar. |
| 2 | `PerformanceMonitoringAspect` | `@MeasurePerformance` (`@Around`) | Metod çalışma süresini (`System.nanoTime()`) ve JVM heap bellek değişimini ölçerek `PerformanceMetricsRegistry`'ye kaydeder. |
| 3 | `ErrorHandlingAspect` | `@HandleErrors` (`@AfterThrowing`) | Fırlatılan istisnaları kategorize eder (`DataValidationException`, `PcaComputationException` vb.) ve `logs/errors.log` dosyasına kaydeder. |
| 4 | `DataValidationAspect` | `@ValidateData` (`@Before`) | Boş/null veri, `NaN`/`Infinity`, negatif değer, botanik aralık dışı ölçüm ve geçersiz PCA bileşen sayısı kontrollerini metod çalışmadan önce uygular. |

---

## Proje Dizin Yapısı

```text
iris-pca-aop/
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/irispca/
    │   │   ├── IrisPcaAopApplication.java
    │   │   ├── annotation/
    │   │   │   ├── HandleErrors.java
    │   │   │   ├── LogExecution.java
    │   │   │   ├── MeasurePerformance.java
    │   │   │   └── ValidateData.java
    │   │   ├── aspect/
    │   │   │   ├── DataValidationAspect.java
    │   │   │   ├── ErrorHandlingAspect.java
    │   │   │   ├── LoggingAspect.java
    │   │   │   └── PerformanceMonitoringAspect.java
    │   │   ├── exception/
    │   │   │   ├── DataValidationException.java
    │   │   │   └── PcaComputationException.java
    │   │   ├── model/
    │   │   │   ├── DatasetSummary.java
    │   │   │   ├── FeatureStatistics.java
    │   │   │   ├── IrisRecord.java
    │   │   │   ├── PcaResult.java
    │   │   │   ├── PerformanceMetric.java
    │   │   │   └── PreprocessedDataset.java
    │   │   ├── runner/
    │   │   │   └── IrisPcaPipelineRunner.java
    │   │   └── service/
    │   │       ├── DataPreprocessingService.java
    │   │       ├── DatasetExplorationService.java
    │   │       ├── IrisDataLoaderService.java
    │   │       ├── PcaAnalysisService.java
    │   │       ├── PerformanceMetricsRegistry.java
    │   │       └── VisualizationService.java
    │   └── resources/
    │       ├── application.properties
    │       ├── logback-spring.xml
    │       └── data/iris.csv
    └── test/
        └── java/com/irispca/
            ├── AopIntegrationTest.java
            └── PcaAnalysisServiceTest.java
```

---

## Kurulum ve Çalıştırma

### Gereksinimler
- **Java 21** (JDK 21+)
- **Apache Maven 3.9+**

### Uygulamayı Çalıştırma
```bash
git clone <repo-url>
cd iris-pca-aop
mvn spring-boot:run
```

---

## Üretilen Çıktılar ve Grafikler

Uygulama çalıştırıldığında aşağıdaki dosyalar otomatik olarak üretilir:

- **Grafikler (`output/charts/`):**
  - `01_pca_2d_scatter.png` — Iris türlerine göre renklendirilmiş 2D PCA dağılım grafiği (PC1 vs PC2)
  - `02_scree_explained_variance.png` — Bileşen bazlı bireysel ve kümülatif açıklanan varyans oranları (Scree Plot)
  - `03_pca_loadings.png` — PC1 ve PC2 özvektör öznitelik yükleri
  - `04_aop_performance_metrics.png` — AOP ile ölçülen metod ortalama çalışma süreleri (ms)
- **Performans Raporu (`output/reports/`):**
  - `performance_report.csv` — Tüm metod çağrı sayıları, hata sayıları, toplam/ortalama/min/maks süreler ve bellek değişimleri
- **Log Dosyaları (`logs/`):**
  - `iris-pca-aop.log` — Tüm işlem adımları, doğrulama ve performans logları
  - `errors.log` — `ErrorHandlingAspect` tarafından yakalanan hata kayıtları

### Örnek Görseller

#### 2D PCA Projeksiyonu (PC1 vs PC2)
![2D PCA Scatter](output/charts/01_pca_2d_scatter.png)

#### Açıklanan ve Kümülatif Varyans Oranları (Scree Plot)
![Scree Plot](output/charts/02_scree_explained_variance.png)

#### PCA Öznitelik Yükleri (Loadings)
![PCA Loadings](output/charts/03_pca_loadings.png)

#### AOP Metod Performans Süreleri
![AOP Performance](output/charts/04_aop_performance_metrics.png)

---

## Testler

Birim testleri (PCA matematiksel doğruluğu, Iris veri seti bütünlüğü) ve Spring AOP entegrasyon testlerini (zamanlama, doğrulama, hata yakalama) çalıştırmak için:

```bash
mvn test
```

---

## Grup Üyeleri

- *(Grup üyelerinin ad-soyad ve öğrenci numaralarını buraya ekleyiniz — en fazla 3 kişi)*
