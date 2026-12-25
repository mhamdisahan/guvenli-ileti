# Güvenli İleti — Kurulum ve güvenlik

Kaynak dizilimi ve yerel çalışma için proje kökündeki README.md dosyasına, bağımsız VPS için VPS-KURULUM.md dosyasına bakın.

- Yerel profil yalnızca loopback bağlantılarını kullanır. Doğrulama kodları ve mesaj anahtarları demo test kutusuna yazılır.
- Dış sunucuda PostgreSQL Docker ağı içinde çalışır. İstemci HTTPS üzerinden Caddy'ye bağlanır.
- Uygulama hesaplarını sunucu yöneticisi komut satırından açar. Parolalar PBKDF2 ile özetlenir, tek kullanımlık kodlar kısa süreyle geçerlidir ve oturum belirteçlerinin özetleri veritabanında tutulur.
- Mesaj ve dosyalar istemcide şifrelenir. Anahtar teslimi yerel test kutusu veya yapılandırılan bağımsız SMS sağlayıcısı üzerinden yapılır. Sağlayıcı kullanılan dağıtımda anahtarlar SMS kanalından geçer.
- Dağıtıma ait .env dosyasını kaynak kontrolüne almayın ve AUTH_CHALLENGE_SECRET değerini değiştirmeden güvenli biçimde saklayın.