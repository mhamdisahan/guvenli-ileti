# Güvenli İleti · Bağımsız VPS kurulumu

Bu dağıtım kendi PostgreSQL veritabanını ve uygulama hesaplarını kullanır. Giriş, parola ve Twilio üzerinden gönderilen tek kullanımlık kodla tamamlanır. Windows istemcisi giriş ekranında kullanıcı adı, parola ve giriş türünü, ardından SMS kodunu ister. Sunucu adresini Windows başlatıcısına girersiniz.

## VPS

1. Docker Engine ve Docker Compose eklentisi kurulu bir Linux VPS hazırlayın. Bir alan adının DNS kaydını VPS'ye yönlendirin ve TCP 80 ile 443 portlarını açın. Caddy bu alan adı için HTTPS sertifikasını alır. [Caddy HTTPS kurulumu](https://caddyserver.com/docs/quick-starts/https)
2. Twilio'da SMS gönderebilen bir Messaging Service ve bu hesapta mesaj oluşturma yetkisi olan bir API anahtarı oluşturun. Alıcı ülke ve numaraları için gönderim izinlerini Twilio konsolundan kontrol edin. [Twilio Messaging API](https://www.twilio.com/docs/messaging/api/message-resource)
3. Arşivi VPS'ye çıkarın. Aşağıdaki komutları `compose.yml` dosyasının olduğu dizinde çalıştırın.

```bash
cp .env.example .env
chmod 600 .env
openssl rand -hex 32
openssl rand -hex 32
openssl rand -hex 32
```

`.env` dosyasına ilk çıktıyı `POSTGRES_ADMIN_PASSWORD`, ikinciyi `POSTGRES_PASSWORD`, üçüncüyü `AUTH_CHALLENGE_SECRET` olarak girin. `APP_DOMAIN` değerine protokolsüz alan adını, `TWILIO_*` alanlarına Twilio bilgilerini yazın. `AUTH_CHALLENGE_SECRET` değerini sabit tutun. Bu değer, saklanan mesaj anahtarlarını ve bekleyen SMS kayıtlarını açmak için kullanılır.

```bash
docker compose up -d --build
docker compose ps
curl -fsS https://ileti.example.com/actuator/health
```

`ileti.example.com` yerine kendi alan adınızı kullanın. Sağlık yanıtı `UP` olmalıdır. PostgreSQL ve Java arka ucu Docker ağı üzerinden erişilir. Dışarıya Caddy'nin HTTP ve HTTPS portları açılır. Veritabanı şeması boş bir PostgreSQL birimi ilk oluşturulduğunda yüklenir.

## Kullanıcı oluşturma

```bash
docker compose exec backend java \
  -Dloader.main=com.guvenliileti.kripto.service.impl.StandaloneAccountCommand \
  -cp /app/guvenli-ileti.jar org.springframework.boot.loader.launch.PropertiesLauncher \
  ayse '+905XXXXXXXXX' ADMIN 'Ayşe' 'Yılmaz'
```

Telefon yer tutucusunu gerçek uluslararası numarayla değiştirin. Parolayı terminalin istediği anda yazın. Normal kullanıcı için `ADMIN` yerine `USER` kullanın. Aynı kullanıcı adıyla tekrar çalıştırmak parolayı, telefonu ve rolü günceller, açık oturumları kapatır.

## Windows'ta açma ve sunum

1. `.local/windows/Windows-Istemci` klasörünün tamamını Windows bilgisayarına kopyalayın. `SunucuyaBaglan.cmd` dosyasını çalıştırıp `https://ileti.example.com` biçiminde kendi adresinizi girin.
2. Oluşturduğunuz uygulama hesabıyla giriş yapın. Gösterimde bir yönetici hesabı bulunsa bile mesajlaşma akışını normal kullanıcıyla gösterebilirsiniz.
3. Telefonunuza gelen altı haneli kodu **SMS Doğrulaması** ekranına girip **Doğrula ve giriş yap** düğmesine basın.
4. Mesajlaşmayı göstermek için ikinci bir hesap oluşturun. İlk hesaptan **Şifreli Metin Gönder** ekranıyla ikinci hesaba bir ileti yollayın. İkinci hesapta **Şifreli Metin Oku** ekranını açın. Mevcut mesaj anahtarı teslim akışı da Twilio SMS kullanır. Örnek içerik ve size ait test numaralarıyla gösterim yapın.

## İşletim

- Arka uç logları için `docker compose logs --tail=100 backend` kullanın.
- `docker compose down` hizmetleri durdurur ve veritabanı birimini korur.
- Mimari ve kaynak kodu arşivde yer alır. Windows istemcisi kendi Java çalışma zamanıyla gelir.
