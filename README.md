# Super App

Parçaları LEGO gibi takıp kendi aracını kurduğun Android uygulaması.

- `app/src/main/assets/web/app.js`: çekirdek (araç kurma, çalıştırma, sonuçlar)
- `app/src/main/assets/web/parcalar/`: parçalar ve `katalog.json`
- `app/src/main/java`: telefon tarafı (ses çözme, ses tanıma, çeviri, seslendirme, kaydetme)
- `yerel/`: TinyASR ses motorunun köprüsü ve derlemesi

## Yeni parça ekleme

1. `parcalar/` klasörüne `<id>.js` ekle. Başındaki `/*PARCA ... */` tanımı adı, giriş ve çıkış türünü, izinleri ve ayarları yazar.
2. Var olan bir parçayı değiştirdiysen `surum` sayısını artır.
3. `python3 araclar/katalog.py` çalıştır ve gönder.

Telefondaki uygulama yeni parçayı "Parça kutusu" ekranındaki yenile düğmesiyle görür. Bunun için depo herkese açık olmalı.

Parçalar ayrı bir Worker içinde çalışır: internete, ekrana ve telefona doğrudan erişemez, yalnızca tanımında yazan izinleri çekirdekten isteyebilir. Katalogdaki özet dosyanın bozulmadığını gösterir; güven, deponun kendisine dayanır.

## İmza

`app/imza.jks` deneme imzasıdır ve parolası depoda açıktır. Uygulama başkalarına dağıtılmadan önce gizli bir imzayla değiştirilmeli.

## Kullanılanlar

TinyASR (Apache 2.0, `yerel/TINYASR-LICENSE.txt`), Silero VAD (MIT), Google ML Kit Translate.
