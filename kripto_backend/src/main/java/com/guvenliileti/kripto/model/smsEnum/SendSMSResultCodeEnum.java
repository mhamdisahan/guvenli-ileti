package com.guvenliileti.kripto.model.smsEnum;

public enum SendSMSResultCodeEnum { //ilker note kullanılmadı kaldırılabilir
    NO_ERROR(0, "No error"),
    USER_NOT_FOUND(-1, "Girilen bilgilere sahip bir kullanici bulunamadi."),
    USER_PASSIVE(-2, "Kullanici pasif durumda."),
    USER_BLOCKED(-3, "Kullanici bloke durumda."),
    USER_ACCOUNT_NOT_FOUND(-4, "Kullanici hesabi bulunamadi."),
    USER_ACCOUNT_PASSIVE(-5, "Kullanici hesabi pasif durumda."),
    RECORD_NOT_FOUND(-6, "Kayit bulunamadi."),
    INVALID_XML_REQUEST(-7, "Hatali xml istek yapisi."),
    INVALID_PARAMETERS(-8, "Alinan parametrelerden biri veya birkaci hatali."),
    PREPAID_ACCOUNT_NOT_FOUND(-9, "Prepaid hesap bulunamadi."),
    TEMPORARY_SERVICE_INTERRUPTION(-10, "Operator servisinde gecici kesinti."),
    START_DATE_DIFF_LESS_THAN_30_MIN(-11, "Baslangic tarihi ile su an ki zaman arasindaki fark 30 dakikadan az."),
    END_DATE_DIFF_MORE_THAN_30_DAYS(-12, "Bitis tarihi ile su an ki zaman arasindaki fark 30 gunden fazla."),
    INVALID_SENDER_INFO(-13, "Gecersiz gonderici bilgisi."),
    NO_SENDING_AUTHORITY(-14, "Hesaba ait SMS gonderim yetkisi bulunmuyor."),
    MESSAGE_CONTENT_EMPTY_OR_EXCEEDS_LIMIT(-15, "Mesaj icerigi bos veya limit olan karakter sayisini asiyor."),
    INVALID_RECIPIENT_INFO(-16, "Gecersiz alici bilgisi."),
    PARAMETER_MISMATCH(-17, "Parametre adetleri ile sablon icerisindeki parametre adedi uyusmuyor."),
    MULTIPLE_ERRORS_IN_SENDING(-18, "Gonderim icerisinde birden fazla hata mevcut. MessageId kontrol edilmelidir."),
    DUPLICATE_SENDING_REQUEST(-19, "Mukerrer gonderim istegi."),
    NO_INFO_MESSAGE_REQUESTED(-20, "Bilgilendirme mesaji almak istemiyor."),
    NUMBER_BLACKLISTED(-21, "Numara karalistede."),
    UNAUTHORIZED_IP_ADDRESS(-22, "Yetkisiz IP Adresi."),
    USER_AUTHORIZATION_MISSING(-23, "Kullanici yetkisi bulunmamaktadir."),
    PACKAGE_ALREADY_APPROVED(-24, "Belirtilen paket zaten onaylanmistir."),
    PACKAGE_NOT_APPROVED_FOR_ID(-25, "Belirtilen Id icin onaylanmamis bir paket bulunamadi."),
    COMMITMENT_PERIOD_EXPIRED(-26, "Taahhut suresi zaman asimina ugradi."),
    COMMITMENT_AMOUNT_EXCEEDED(-27, "Taahhut miktari asildi."),
    USER_SEND_LIMIT_EXCEEDED(-28, "Kullanici gonderim limiti asildi."),
    START_DATE_CANNOT_BE_GREATER(-29, "Baslangic tarihi bitis tarihinden buyuk olamaz."),
    SYSTEM_ERROR(-1000, "SYSTEM_ERROR");

    private final int code;
    private final String description;

    SendSMSResultCodeEnum(int code, String description) {
        this.code = code;
        this.description = description;
    }

    public int getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public static String getDescriptionByCode(int code) {
        for (SendSMSResultCodeEnum resultCode : values()) {
            if (resultCode.getCode() == code) {
                return resultCode.getDescription();
            }
        }
        return "Error code not found.";
    }
}
