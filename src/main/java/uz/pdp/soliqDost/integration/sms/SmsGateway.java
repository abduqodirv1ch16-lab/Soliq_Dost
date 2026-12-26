package uz.pdp.soliqDost.integration.sms;

/**
 * SMS provayderi chegarasi. Haqiqiy provayder (masalan, mahalliy SMS shlyuz) tanlanganda uning shartlari
 * rasmiy hujjatidan o'qilib, shu interfeysning yangi amalga oshirishi yoziladi; boshqa kod o'zgarmaydi.
 */
public interface SmsGateway {
    void send(String phone, String text);
}
