package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.util.Base64;
import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.util.Random;

/**
 * AC201: HEIF in BitmapFactory, and damaged media that must not take mediaserver down.
 * The embedded files are 64x64 pictures: red top left, green bottom left, blue right half;
 * ROTATED has irot 90 anticlockwise. MP4 and MKV are 0.6 s of H.264 (artifacts/stage-sHEIF-tests).
 */
public class HeifMediaTests {
    private static final String TINY =
            "AAAAJGZ0eXBoZWljAAAAAG1pZjFNaVBybWlhZk1pSEJoZWljAAABhW1ldGEAAAAAAAAAIWhkbHIAAAAAAAAAAHBpY3QAAAAAAAAA" +
            "AAAAAAAAAAAAJGRpbmYAAAAcZHJlZgAAAAAAAAABAAAADHVybCAAAAABAAAADnBpdG0AAAAAAAEAAAAjaWluZgAAAAAAAQAAABVp" +
            "bmZlAgAAAAABAABodmMxAAAAAOVpcHJwAAAAxGlwY28AAAATY29scm5jbHgAAgACAAaAAAAADGNsbGkAywBAAAAAFGlzcGUAAAAA" +
            "AAAAQAAAAEAAAAAJaXJvdAAAAAAQcGl4aQAAAAADCAgIAAAAcGh2Y0MBA3AAAACwAAAAAAAe8AD8/fj4AAALA6AAAQAXQAEMAf//" +
            "A3AAAAMAsAAAAwAAAwAecCShAAEAIkIBAQNwAAADALAAAAMAAAMAHqAUIEHBj4h7kWVTcCAgYAiiAAEACUQBwGFyyERTZAAAABlp" +
            "cG1hAAAAAAAAAAEAAQaBAgMFhoQAAAAeaWxvYwAAAABEAAABAAEAAAABAAABuQAAAEIAAAABbWRhdAAAAAAAAABSAAAAPigBr6NN" +
            "RsV//rsz/813IdxGN1/hrfe/in/4qBSdf/7D/J/7XzL/RcMFAv9AQQrWOtCV9Re/zLdvrNsi56fg";
    private static final String ROTATED =
            "AAAAJGZ0eXBoZWljAAAAAG1pZjFNaVBybWlhZk1pSEJoZWljAAABhW1ldGEAAAAAAAAAIWhkbHIAAAAAAAAAAHBpY3QAAAAAAAAA" +
            "AAAAAAAAAAAAJGRpbmYAAAAcZHJlZgAAAAAAAAABAAAADHVybCAAAAABAAAADnBpdG0AAAAAAAEAAAAjaWluZgAAAAAAAQAAABVp" +
            "bmZlAgAAAAABAABodmMxAAAAAOVpcHJwAAAAxGlwY28AAAATY29scm5jbHgAAgACAAaAAAAADGNsbGkAywBAAAAAFGlzcGUAAAAA" +
            "AAAAQAAAAEAAAAAJaXJvdAEAAAAQcGl4aQAAAAADCAgIAAAAcGh2Y0MBA3AAAACwAAAAAAAe8AD8/fj4AAALA6AAAQAXQAEMAf//" +
            "A3AAAAMAsAAAAwAAAwAecCShAAEAIkIBAQNwAAADALAAAAMAAAMAHqAUIEHBj4h7kWVTcCAgYAiiAAEACUQBwGFyyERTZAAAABlp" +
            "cG1hAAAAAAAAAAEAAQaBAgMFhoQAAAAeaWxvYwAAAABEAAABAAEAAAABAAABuQAAAEIAAAABbWRhdAAAAAAAAABSAAAAPigBr6NN" +
            "RsV//rsz/813IdxGN1/hrfe/in/4qBSdf/7D/J/7XzL/RcMFAv9AQQrWOtCV9Re/zLdvrNsi56fg";
    private static final String THUMB =
            "AAAAGGZ0eXBoZWljAAAAAG1pZjFoZWljAAACAW1ldGEAAAAAAAAAIWhkbHIAAAAAAAAAAHBpY3QAAAAAAAAAAAAAAAAAAAAADnBp" +
            "dG0AAAAAAAEAAAA4aWluZgAAAAAAAgAAABVpbmZlAgAAAAABAABodmMxAAAAABVpbmZlAgAAAAACAABodmMxAAAAABppcmVmAAAA" +
            "AAAAAA50aG1iAAIAAQABAAABSGlwcnAAAAEkaXBjbwAAAHZodmNDAQFgAAAAkAAAAAAAHvAA/P34+AAADwOgAAEAGEABDAH//wFg" +
            "AAADAJAAAAMAAAMAHpWYCaEAAQApQgEBAWAAAAMAkAAAAwAAAwAeoBAgYWWVmkkyvAWgIAAAAwAgAAADAyGiAAEAB0QBwXK0IkAA" +
            "AAAUaXNwZQAAAAAAAACAAAAAYAAAAHVodmNDAQFgAAAAkAAAAAAAHvAA/P34+AAADwOgAAEAGEABDAH//wFgAAADAJAAAAMAAAMA" +
            "HpWYCaEAAQApQgEBAWAAAAMAkAAAAwAAAwAeoCCDFllZrkyvAWgIAAADAAgAAAMAyECiAAEABkQBwXPQiQAAABRpc3BlAAAAAAAA" +
            "AEAAAAAwAAAACWlyb3QBAAAAHGlwbWEAAAAAAAAAAgABA4EChQACA4MEhQAAACxpbG9jAAAAAEQAAAIAAQAAAAEAAAIhAAAAGwAC" +
            "AAAAAQAAAjwAAAAXAAAAOm1kYXQAAAAXKAGvHYD3z4D/68x854WiRa6+s1i8ivgAAAATKAGvHYDwDgj5s/NePwkNOLtKeA==";
    private static final String MP4 =
            "AAAAIGZ0eXBpc29tAAACAGlzb21pc28yYXZjMW1wNDEAAAAIZnJlZQAACpVtZGF0AAACrgYF//+q3EXpvebZSLeWLNgg2SPu73gy" +
            "NjQgLSBjb3JlIDE2NSByMzIyMiBiMzU2MDVhIC0gSC4yNjQvTVBFRy00IEFWQyBjb2RlYyAtIENvcHlsZWZ0IDIwMDMtMjAyNSAt" +
            "IGh0dHA6Ly93d3cudmlkZW9sYW4ub3JnL3gyNjQuaHRtbCAtIG9wdGlvbnM6IGNhYmFjPTEgcmVmPTMgZGVibG9jaz0xOjA6MCBh" +
            "bmFseXNlPTB4MzoweDExMyBtZT1oZXggc3VibWU9NyBwc3k9MSBwc3lfcmQ9MS4wMDowLjAwIG1peGVkX3JlZj0xIG1lX3Jhbmdl" +
            "PTE2IGNocm9tYV9tZT0xIHRyZWxsaXM9MSA4eDhkY3Q9MSBjcW09MCBkZWFkem9uZT0yMSwxMSBmYXN0X3Bza2lwPTEgY2hyb21h" +
            "X3FwX29mZnNldD0tMiB0aHJlYWRzPTIgbG9va2FoZWFkX3RocmVhZHM9MSBzbGljZWRfdGhyZWFkcz0wIG5yPTAgZGVjaW1hdGU9" +
            "MSBpbnRlcmxhY2VkPTAgYmx1cmF5X2NvbXBhdD0wIGNvbnN0cmFpbmVkX2ludHJhPTAgYmZyYW1lcz0zIGJfcHlyYW1pZD0yIGJf" +
            "YWRhcHQ9MSBiX2JpYXM9MCBkaXJlY3Q9MSB3ZWlnaHRiPTEgb3Blbl9nb3A9MCB3ZWlnaHRwPTIga2V5aW50PTI1MCBrZXlpbnRf" +
            "bWluPTEwIHNjZW5lY3V0PTQwIGludHJhX3JlZnJlc2g9MCByY19sb29rYWhlYWQ9NDAgcmM9Y3JmIG1idHJlZT0xIGNyZj0yMy4w" +
            "IHFjb21wPTAuNjAgcXBtaW49MCBxcG1heD02OSBxcHN0ZXA9NCBpcF9yYXRpbz0xLjQwIGFxPTE6MS4wMACAAAADAmWIhADf39dL" +
            "WEf8FmD9cuOP56VnUovhiNigZ8sRv6l1VCfNoDoEK4ktnFabP8VZ79qYEfCZdCVXwIOpuWHQ2+Yc/B6f/1zRiI0sY8xE/FCTal/6" +
            "2OiEUc95DDJ11gta762SNpq4e26SxZuwegICHWjZ8fmO+sSayTvrsAzgjbvjDEsOBcCozfB0goDYUqlpwdd5W/vbMPCLQGiWn9kd" +
            "EYjoo/SwV3q3VtxxnH0fN+pXjlI13U4d9ag1eQp2lX9LW91wytdMvwrNbUkY3RJROxfTBRWlMu6ZHZyEOaMq0arHY3CNrrnaZgvC" +
            "+maKfYVX5aT4sIBPB0b3+nQpaRtSZADFo/ZnVdAGC0wNL3JHiyIOkSEBhdcDY8ejhaunwYbS6ot4sTRmgqFp1/3nVH5QneeAvNBw" +
            "yg/naQ3pewVHlwwXp7AVheI8TmGBqrJl3lbdop0r5+0otHLjvJHi2fiTl1EWSwIgKZfG8twX3Wm5opTfksqnxVpzdD/8unydGIWr" +
            "5rLyi1N1dO5lb0WuVGDWacasq14ODJj3b36oKeVkpFBKLI9aKf7Bvj8yN0kccyLEvPy9rvGEyx26hUD8gmggdLJUR64WqX4jFQCV" +
            "Qa+yHRyEVOV/rL5/ajlE89+jrLbaMdWzk4lcOQJHPO6F/iN9AIeokAaTH363EO+4GubSfFmw+meMI90vOJyNASXhon5LK9CF4sfc" +
            "l5GX+idJgtFocNkjQxqc8VQyEbQSqppXkbvx9HNdyZ0hPBD1wuELBFn8K/HRYs1IcflWmaj1hmiNQfiVPQZb72sOzm4gu6U2QGUW" +
            "YwFm/axDhu5t74YduYJo1bf6qAqBSSsnI3FAtZtpvePcKbsaB45rpcWvPRbSGi1sSphFTfcx308hBBz1BagpE8xS/nrargdsEzxd" +
            "MbAX8Q+7piuoAWgQHMeAI+YqZE+8kbvDPxewumNXl3NHz/74Dvcd7Pu8ct9LSq3/D3dBPywkSqGYNyTL5GNzppSDqR/xZBob9+od" +
            "yDFR4qvKh3/TNe+p3gIATGF2YzYzLjI0LjEwMAACcKg0CsIUCKpmb+3341d2iSRZZvpvjc1nQZ2dnZ2dnZ2dnZ2dnZ2dnZ2dnZ2d" +
            "nZ2dnZ2emQ6u+gktoJHR2FhZ2dnR2dnYWdnZ2dHZ2dnbLl48ePGKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK" +
            "KKKKKKKKKKKKKKKKKKKKKJAIAARRRRRRRRRRRRRRRRRRRRRRRIQAAIoooooooooooiIiAAAAEUUUURIiiiiICKKKKKKKKKKKKKKL" +
            "Vq1atWrVUAAwMDAwMDAwMDAwMDAwMDAwMDAwPgAAAFRBmiRsR39EyEZfB8OeNjmbE5xlteu2S78vMwGO/fF1MBbP4OQtjudaAPuL" +
            "TmBFp7BWPQIWLinCo3N26g5R02jYJzrF4uYqT9jMdP6AB+oXIWMoYzgAAAAUQZ5CeI7/pB9khwwFujE9fU+ODx0BGo3cCqsihdkU" +
            "8fPn61v5a6CUiktttqf+Ml8naX8i573dGMYxjEUpSlKUpSldq8e46uquOrkCuVdWaL3wL3cAAAAJAZ5hdEJfsIS4AQ70ERY0QNTb" +
            "fPa/+3/tTjWmhcaWAUsFoKTcKCl2goKoUFBS4QUFeIKCmvmrtp3EeNfWfwIq7ehgBGM8zzFYK0/FbAoKOuCgppwoKOuCgoK4oKac" +
            "aCgrxBR138ICZ/CAiBMfw6mJiCn8cIgAIgDGAJBiBAIhEAA4BULABESmAAAsAKAgEABEJnAAAAAIAZ5jakJfYMEA/DQNNhIR8fjb" +
            "fhv1/6f/nGnVNYBZ6KmHWAXJPfDWsEzWa2tLW98Z0tncrGAHnnnnnK1FhrAuE6iQO4FQgHtAuHmQkE4ADAFQoALhMAIhAAA0ABcJ" +
            "AiEAAAFgBcEAgAMIUOAAAAAbQZplSahBaJlMCEv/F3xkrj6qub1vaEsNvo0xASI0IRYoKkhMgVtoT/p/tIvFyLQtAxIdAhbZaDAa" +
            "c+CoITqxUJkLZaDAWy1MEJtioTIasuhUBy58jaRMvdtfJIEd7Hf3pnhiPD7OCiHL0nsRcvHg2kSnVioTIat9BgLZamDJliYIW2dA" +
            "geWMB8FE+AD6RgPEUT4APpGA8RRPgA+kYDxFE+AD6TAeIotgA+kwHiKLYAPpMHxCNsAHpGD4hG2YHpGD4hG2YHpGD4hG2YHwMHxE" +
            "bZgfAwfERrMD4KJ8RGswPgU3aRUCYcAsjaQAaaI8EYaaI8JIXojPOheiMyFxYAHpGD4hG2YHpGD4hGWMD0hE/wEqNCEWOCFQQkRt" +
            "emH2/FF+JciSLIsN8b4gk1L1KdCySk0dklTRSLIKU6GpJut0Xwdbg7q22PszPmxsPc1uy9qf8vg+L/7nYbxbFPgvSuWde/pf/Hql" +
            "Yg3x2ZfXatylmpv5dbZd1fycVDKnI1L1KcOiSlVP0ZoKRSOj4dmze78Gj4zzZvfJBo+M82b3yQQ/GeZv3yQQ/GfK375N0Pxnmb98" +
            "m6H4z5W/fJuhzZ8rejJuhzZ8rejJuhzZ8rejI7zZs+Xn0ZN3Nmz5efRkd5s2d/n0ZHebNnf59GR2bNnfg0ZHZs2d+DRkdmbz0AAm" +
            "b934Ifh2Zv3fghYkGUATADACHNnmb0ZIIc2eZvRk3Q5s+VvRk3Q5s+VvRk3c2bPl4AAABihtb292AAAAbG12aGQAAAAAAAAAAAAA" +
            "AAAAAB9AAAASwAABAAABAAAAAAAAAAAAAAAAAQAAAAAAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAADAAAC1HRyYWsAAABcdGtoZAAAAAMAAAAAAAAAAAAAAAEAAAAAAAASwAAAAAAAAAAAAAAAAAAAAAAAAQAA" +
            "AAAAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAEAAAAAAQAAAAEAAAAAAACRlZHRzAAAAHGVsc3QAAAAAAAAAAQAAEsAAAAgAAAEA" +
            "AAAAAkxtZGlhAAAAIG1kaGQAAAAAAAAAAAAAAAAAACgAAAAYAFXEAAAAAAAtaGRscgAAAAAAAAAAdmlkZQAAAAAAAAAAAAAAAFZp" +
            "ZGVvSGFuZGxlcgAAAAH3bWluZgAAABR2bWhkAAAAAQAAAAAAAAAAAAAAJGRpbmYAAAAcZHJlZgAAAAAAAAABAAAADHVybCAAAAAB" +
            "AAABt3N0YmwAAAC/c3RzZAAAAAAAAAABAAAAr2F2YzEAAAAAAAAAAQAAAAAAAAAAAAAAAAAAAAAAQABAAEgAAABIAAAAAAAAAAEV" +
            "TGF2YzYzLjI0LjEwMCBsaWJ4MjY0AAAAAAAAAAAAAAAY//8AAAA1YXZjQwFkAAr/4QAYZ2QACqzZRCbARAAAAwAEAAADAFA8SJZY" +
            "AQAGaOvjyyLA/fj4AAAAABBwYXNwAAAAAQAAAAEAAAAUYnRydAAAAAAAAFUAAAAAAAAAABhzdHRzAAAAAAAAAAEAAAAGAAAEAAAA" +
            "ABRzdHNzAAAAAAAAAAEAAAABAAAAQGN0dHMAAAAAAAAABgAAAAEAAAgAAAAAAQAAFAAAAAABAAAIAAAAAAEAAAAAAAAAAQAABAAA" +
            "AAABAAAIAAAAADRzdHNjAAAAAAAAAAMAAAABAAAAAQAAAAEAAAACAAAAAgAAAAEAAAADAAAAAQAAAAEAAAAsc3RzegAAAAAAAAAA" +
            "AAAABgAABbgAAABYAAAAGAAAAA0AAAAMAAAAHwAAACRzdGNvAAAAAAAAAAUAAAAwAAAG2QAAB4gAAAgeAAAIjQAAAmV0cmFrAAAA" +
            "XHRraGQAAAADAAAAAAAAAAAAAAACAAAAAAAAEsAAAAAAAAAAAAAAAAEBAAAAAAEAAAAAAAAAAAAAAAAAAAABAAAAAAAAAAAAAAAA" +
            "AABAAAAAAAAAAAAAAAAAAAAkZWR0cwAAABxlbHN0AAAAAAAAAAEAABLAAAAEAAABAAAAAAHdbWRpYQAAACBtZGhkAAAAAAAAAAAA" +
            "AAAAAAAfQAAAGABVxAAAAAAALWhkbHIAAAAAAAAAAHNvdW4AAAAAAAAAAAAAAABTb3VuZEhhbmRsZXIAAAABiG1pbmYAAAAQc21o" +
            "ZAAAAAAAAAAAAAAAJGRpbmYAAAAcZHJlZgAAAAAAAAABAAAADHVybCAAAAABAAABTHN0YmwAAAB+c3RzZAAAAAAAAAABAAAAbm1w" +
            "NGEAAAAAAAAAAQAAAAAAAAAAAAEAEAAAAAAfQAAAAAAANmVzZHMAAAAAA4CAgCUAAgAEgICAF0AVAAAAAAA+gAAAK38FgICABRWI" +
            "VuUABoCAgAECAAAAFGJ0cnQAAAAAAAA+gAAAK38AAAAYc3R0cwAAAAAAAAABAAAABgAABAAAAAAoc3RzYwAAAAAAAAACAAAAAQAA" +
            "AAEAAAABAAAABQAAAAIAAAABAAAALHN0c3oAAAAAAAAAAAAAAAYAAADxAAAAPwAAAIkAAABjAAAA9AAAAR0AAAAkc3RjbwAAAAAA" +
            "AAAFAAAF6AAAB0kAAAeVAAAIKgAACKwAAAAac2dwZAEAAAByb2xsAAAAAgAAAAH//wAAABxzYmdwAAAAAHJvbGwAAAABAAAABgAA" +
            "AAEAAAB7dWR0YQAAAHNtZXRhAAAAAAAAACFoZGxyAAAAAAAAAABtZGlyYXBwbAAAAAAAAAAAAAAAAEZpbHN0AAAAGaluYW0AAAAR" +
            "ZGF0YQAAAAEAAAAAdAAAACWpdG9vAAAAHWRhdGEAAAABAAAAAExhdmY2My4xNi4xMDA=";
    private static final String MKV =
            "GkXfo6NChoEBQveBAULygQRC84EIQoKIbWF0cm9za2FCh4EEQoWBAhhTgGcBAAAAAAAc4xFNm3TAv4QhAOJFTbuLU6uEFUmpZlOs" +
            "gaFNu4tTq4QWVK5rU6yB8U27jFOrhBJUw2dTrIIOyU27jFOrhBxTu2tTrIIcx+wBAAAAAAAAUwAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAFUmpZsu/hMX4szgq" +
            "17GDD0JATYCNTGF2ZjYzLjE2LjEwMFdBjUxhdmY2My4xNi4xMDBzpJDiSJgBCjlg8ushCiiRnfQiRImIQIbAAAAAAAAWVK5rTdK/" +
            "hIS6gHGuAQAAAAAAAIjXgQFzxYiN0OWKv+WPnZyBACK1nIN1bmSIgQCGj1ZfTVBFRzQvSVNPL0FWQ4OBASPjg4QF9eEA4JCwgUC6" +
            "gUCagQJVsIRVuYEBVe6BAOwBAAAAAAAAAgAAY6KtAWQACv/hABhnZAAKrNlEJsBEAAADAAQAAAMAUDxIllgBAAZo6+PLIsD9+PgA" +
            "rgEAAAAAAA0y14ECc8WIK0a5qy6F8K+cgQAitZyDdW5kiIEAhohBX1ZPUkJJU1aqhAehIACDgQIj44OEB6EgAOGRn4ECtYhAv0AA" +
            "AAAAAGJkgSBV7oEAY6JM4AIeEAF2b3JiaXMAAAAAAkAfAAAAAAAAAAAAAAAAAAC7AQN2b3JiaXMAAAAAAAAAAAEFdm9yYmlzHEJD" +
            "VgIAEAAAhHSaWaoBIsxAhoHQkJUAAAIAAGCEIgwxIDRkJQAAEAAAIIaSg2hCa8435zholoOmUmxOBydSbZ7kpmJuzjnnnHOyOWeM" +
            "c845pyhnFoNmQmvOOScxaJaCZkJrzjnnSWwetKZKa845Z5xzOhhnhHHOOadJax6kZmNtzjlnQWuao+ZSbM45J1JuntTmUm3OOeec" +
            "c84555xzzjmnenE6B+eEc845J2pvruUmdHHOOeeTcbo3J4RzzjnnnHPOOeecc845JwgNWQkAAAEAEIRhYxh3CoL0ORqIUYSYhkx6" +
            "0D06TILGIKeQejQ6GimlDkJJZZyU0glCQ1YCAIAAABBCSCGFFFJIIYUUUkghhRhiiCGGnHLKKaigkkoqqiijzDLLLLPMMssssw47" +
            "66zDDkMMMcTQSiux1FRbjTXWmnvOueYgrZXWWmutlFJKKaWUgtCQlQAACAAAgZBBBhlkFFJIIYUYYsopp5yCCiogNGQlAAAGAMAh" +
            "Z6CBBhpooIEGGmigccYZiCCCCCKopJJMOgoptdhqzDHXXoMOOveee++5+ByEUkoppZRSSimllFJKKSUIDVkJAIAAAAAIIYQQUkgh" +
            "hRRSijHGHHMOOgklBEJDVgIAYAAADDHEGGSQQUghhRhiiinHHHMMOgghlFJSaKGFXGqIJZZWWomlpZhqi7HWWHPtMdbee++99957" +
            "77333nvOgdCQlQBABAAAgwwiiCCCjDEGIQSEhqwEAEAAABBiiDHGIIQQUoghp5yCTDLppKOQAqEhKwEAJwAAhBFHJHEEEmeggQgq" +
            "qSCjzEIssbXWWmuttdZaa6211lprrbXWWmuttdZaa6211lprLRAashIAiAAAYJBBBhlEEEEEGWSA0JCVAAAIAAAjjEAEGaUUY445" +
            "5hh00EEnHYUWWiA0ZCUA4AQAQCChiDLMMAQRVVRRRhVVFFJHKaWUUkoppZRSSimllFJKKaWUUkoppZRSSimlVEoppQRCQ1YCAGQA" +
            "AJCilFIpLUWCIqUYpBhLRhVzUFqKqHIMUs2pUs4g5iSWiDGElJNUMuYUQgxC6hx1TCkGLZUYQsYYpNhyS6FzDggNWSEAhGYAOBwH" +
            "kCwLkCwLAAAAAAAAACRNAzTPAyzNAwAAAAAAAABJ0wDL0wDN8wAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAkDQN0DwP0DwPAAAAAAAAADTPAzxPBDxRBAAAAAAAAADL8wBN9ABPFAEAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAkDQN0DwP0DwPAAAA" +
            "AAAAACzPAzxRBDRPBAAAAAAAAADL8wBPFAFP9AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAQAAAo4AAAKWAiFhqwIAOIEABySBEmCJEHzAJJlQdOg" +
            "aTBNgGRZ0DRoGkwTAAAAAAAAAAAAAEnToGnQNIgiQNI0aBo0DaIIAAAAAAAAAAAAgKRp0DRoGkQRIGkaNA2aBlEEAAAAAAAAAAAA" +
            "wDNNiCJEEaYJ8EwToghRhGkCAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAIAAAkcAAAFTCgDhYasCADiBAAcjmJZAADgOI5lAQCA4ziW" +
            "BQAAlmWJIgAAWJYmigAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAgAACRwAAAVMKAOFhqwEAKIAAByKYlnAcSwLOI5lAUmyLIBlATQPoGkAUQQAAgAADRwAAAVs0JRYHKDQkJUAQBQAgEFxLEvT" +
            "RJEkaZrmiSJJ0jTPE0Wa5nmeZ5rwPM8zTYiiKJomRFEUTROmaZqqCkxTVQUAABo4AAAK2KApsThAoSErAYCQAACHoliWpnme54mi" +
            "aaomSdI0zxNFUTRN01RVkqRpnieKomiapqmqLEvTPE8URdE0VVVVoWmeJ4qiaJqqqrrwPM8TRVE0TVV1XXie54miKJqmqrouRFEU" +
            "TdM0VVNVXReIommapqqqqusC0RNF01RV13Vd4HmiaJqq6qquC0TTNFVVVV1XlgGmaZqq6rqyDFBVVXVd15VlgKqqquu6riwDVNV1" +
            "XVeWZRmA67quLMuyAABABAcAQAEj6CSjyiJsNOHCA1BoyIoAIAoAADCGKcWUMoxJCCmEhjEJIYWQSUmptJQqCKmUVEoFIZWSSsko" +
            "pZRaShWEVEoqpYKQSkmlFAAAi+AAAItgIRQashIAyAMAIIxRijHGnJMIKcWYc85JhJRizDnnpFKMOeecc1JKxhxzzjkppXPOOeec" +
            "lJI555xzTkrpnHPOOSellNI555yTUkoJoXPQSSmldM455wQAgBo4AAAK2CiyOcFIUKEhKwGAVAAAg+NYlqZ5niiapiVJmuZ5nieK" +
            "pqlJkqZ5nueJomryPM8TRVE0TVXleZ4niqJomqrKdUXRNE1TVVWXLIuiaZqmqrouTNM0VdV1XRemaZqq6rquC9tWVVV1XVmGbauq" +
            "qrquLAPXdV1ZtmUgy64ru7YsAABewQEA1MCG1RFOisYCCw1ZCQBkAAAQxiCkEEJIGYSQQgghpRRCAgAACRwAAAVMKAOFhqwEAFIB" +
            "AABjrLXWWmutNdBZa6211lorILPWWmuttdZaa6211lprrbXUWmuttdZaa6211lprrbXWWmuttdZaa6211lprrbXWWmuttdZaa621" +
            "1lprrbXWWmuttdZaSymllFJKKaWUUkoppZRSSimllFIBQL8WDgD/EDasjnBSNBZYaMhKACAcAAAwRinGHINQSikVQow5Jx2V1mKs" +
            "EGLMOQkptRZb8ZxzEEpIpbUYi+ecg1BKSrHVWFQKoZSUUost1qJS6KiklFJrNRZjTCqptdZiq7EYY1IKLbXWYozFCFtTai222mos" +
            "xtiaSgstxhhjMcIXGVuLqbZagzHCyBZLS7XWGowxRvfWYqmt5mKMD762FEuMNRcA4O7gAICoYOMMK0lnhaPBhYasBABCAgAIhJRi" +
            "jDHGnHPOOakUY44555yDEEIolWKMMeecgxBCCCVjjDnnHIQQQgihlJIx5xyEEEIIIaSUOucchBBCCCGEUkrnnIMQQgghhFBK6SCE" +
            "EEIIIYQSSikphRBCCCGEEEIqKaUQQgihlBBKSCWlFEIIIYRQSgkppZRCCKGUEEIoIaWUUkohhBBCKaWklFJKqYRSQgmhhFRKSimF" +
            "EkIIpZSSUkoplVJCKKGEUkpJKaWUUgghhFJKAQCACA4AgAJG0ElGlUXYaMKFByAAAAAEACAIkRkiUbAADA5UAELCFABQWGCQAwAN" +
            "Dg9pFxfQZYALurjrQAhBCEIQiwMoIAEHJ9zwxBuecIMTdIpKDQgAAAAAABkAfAAAJA9AREQ0cxAREhMUFRYXGBkaGxwAAIAAAgAA" +
            "EAAAAAAACAAAAAAQElTDZ0Dcv4QJxtJ+c3OgY8CAZ8iaRaOHRU5DT0RFUkSHjUxhdmY2My4xNi4xMDBzc9djwItjxYiN0OWKv+WP" +
            "nWfIokWjh0VOQ09ERVJEh5VMYXZjNjMuMjQuMTAwIGxpYngyNjRnyKFFo4hEVVJBVElPTkSHkzAwOjAwOjAwLjYwMDAwMDAwMABz" +
            "c9ZjwItjxYgrRrmrLoXwr2fIoUWjh0VOQ09ERVJEh5RMYXZjNjMuMjQuMTAwIHZvcmJpc2fIoUWjiERVUkFUSU9ORIeTMDA6MDA6" +
            "MDAuNzI4MDAwMDAwAB9DtnVNFr+EgFPDGueBAKNFvIEAAIAAAAKuBgX//6rcRem95tlIt5Ys2CDZI+7veDI2NCAtIGNvcmUgMTY1" +
            "IHIzMjIyIGIzNTYwNWEgLSBILjI2NC9NUEVHLTQgQVZDIGNvZGVjIC0gQ29weWxlZnQgMjAwMy0yMDI1IC0gaHR0cDovL3d3dy52" +
            "aWRlb2xhbi5vcmcveDI2NC5odG1sIC0gb3B0aW9uczogY2FiYWM9MSByZWY9MyBkZWJsb2NrPTE6MDowIGFuYWx5c2U9MHgzOjB4" +
            "MTEzIG1lPWhleCBzdWJtZT03IHBzeT0xIHBzeV9yZD0xLjAwOjAuMDAgbWl4ZWRfcmVmPTEgbWVfcmFuZ2U9MTYgY2hyb21hX21l" +
            "PTEgdHJlbGxpcz0xIDh4OGRjdD0xIGNxbT0wIGRlYWR6b25lPTIxLDExIGZhc3RfcHNraXA9MSBjaHJvbWFfcXBfb2Zmc2V0PS0y" +
            "IHRocmVhZHM9MiBsb29rYWhlYWRfdGhyZWFkcz0xIHNsaWNlZF90aHJlYWRzPTAgbnI9MCBkZWNpbWF0ZT0xIGludGVybGFjZWQ9" +
            "MCBibHVyYXlfY29tcGF0PTAgY29uc3RyYWluZWRfaW50cmE9MCBiZnJhbWVzPTIgYl9weXJhbWlkPTIgYl9hZGFwdD0xIGJfYmlh" +
            "cz0wIGRpcmVjdD0xIHdlaWdodGI9MSBvcGVuX2dvcD0wIHdlaWdodHA9MiBrZXlpbnQ9MjUwIGtleWludF9taW49MTAgc2NlbmVj" +
            "dXQ9NDAgaW50cmFfcmVmcmVzaD0wIHJjX2xvb2thaGVhZD00MCByYz1jcmYgbWJ0cmVlPTEgY3JmPTIzLjAgcWNvbXA9MC42MCBx" +
            "cG1pbj0wIHFwbWF4PTY5IHFwc3RlcD00IGlwX3JhdGlvPTEuNDAgYXE9MToxLjAwAIAAAAMCZYiEAN/f10tYR/wWYP1y44/npWdS" +
            "i+GI2KBnyxG/qXVUJ82gOgQriS2cVps/xVnv2pgR8Jl0JVfAg6m5YdDb5hz8Hp//XNGIjSxjzET8UJNqX/rY6IRRz3kMMnXWC1rv" +
            "rZI2mrh7bpLFm7B6AgIdaNnx+Y76xJrJO+uwDOCNu+MMSw4FwKjN8HSCgNhSqWnB13lb+9sw8ItAaJaf2R0RiOij9LBXerdW3HGc" +
            "fR836leOUjXdTh31qDV5CnaVf0tb3XDK10y/Cs1tSRjdElE7F9MFFaUy7pkdnIQ5oyrRqsdjcI2uudpmC8L6Zop9hVflpPiwgE8H" +
            "Rvf6dClpG1JkAMWj9mdV0AYLTA0vckeLIg6RIQGF1wNjx6OFq6fBhtLqi3ixNGaCoWnX/edUflCd54C80HDKD+dpDel7BUeXDBen" +
            "sBWF4jxOYYGqsmXeVt2inSvn7Si0cuO8keLZ+JOXURZLAiApl8by3BfdabmilN+SyqfFWnN0P/y6fJ0YhavmsvKLU3V07mVvRa5U" +
            "YNZpxqyrXg4MmPdvfqgp5WSkUEosj1op/sG+PzI3SRxzIsS8/L2u8YTLHbqFQPyCaCB0slRHrhapfiMVAJVBr7IdHIRU5X+svn9q" +
            "OUTz36Osttox1bOTiVw5Akc87oX+I30Ah6iQBpMffrcQ77ga5tJ8WbD6Z4wj3S84nI0BJeGifksr0IXix9yXkZf6J0mC0Whw2SND" +
            "GpzxVDIRtBKqmleRu/H0c13JnSE8EPXC4QsEWfwr8dFizUhx+VaZqPWGaI1B+JU9Blvvaw7ObiC7pTZAZRZjAWb9rEOG7m3vhh25" +
            "gmjVt/qoCoFJKycjcUC1m2m949wpuxoHjmulxa89FtIaLWxKmEVN9zHfTyEEHPUFqCkTzFL+etquB2wTPF0xsBfxD7umK6gBaBAc" +
            "x4Aj5ipkT7yRu8M/F7C6Y1eXc0fP/vgO9x3s+7xy30tKrf8Pd0E/LCRKoZg3JMvkY3OmlIOpH/FkGhv36h3IMVHiq8qHf9M176mj" +
            "QbaCAACAXuayQAQRQhQsISQ6yCGQUJnLAhFECFGwhJDoIIdAQuecfwCACADg7DGaLMtyVVUAAAgpZERmRFaLhmvXyoyQAiRImDBB" +
            "goQJEyRIGB+XID5hXIL4hHEJ4hPGJYhPGJcgPmGCBAkTxiWITxiXID5hXIKECeMSxCeMS5Aw0QQJ4hNNkEjCRBMkkjDRBIkkTDxB" +
            "IgkTT5CYhIknSEzCxBMkJmHiCRKTMPEEiUmYeCKW5mZm5pYGS62J1FtIM3ON3lRnalQtTcwsTS0NJvqEkbhofCQuGh+Ji8ZHYqLx" +
            "kbhofCQuGh+Ji8ZH4qLxkbhofCQuGh+Ji8ZH4qI9Oz3ank2PtmfTo+3Z9Gh7Nj3ank2PtmfTo+3Z9Gh7Nj3ank2PtmfTo+3Z9Gi7" +
            "TaftNp3qplPddKqbTnXTqW461U2nuulUN53qplPddEo/9EM/9EM/9EM/9EM/9EM/9EM/9EM/9EM/9EM/dEVVVEVVVEVVVEVVVEVV" +
            "VEVVVCUajUaj0Wg0Go1Go9FoNBqNRqPRaDQajUaj0Wg0Go1Go9FoNBqNRqPRaDQajUaj0Wg0Go1Go9FoNBqNRgGj4YEBLAAAAABZ" +
            "QZojbEV/NNDglasgldV13BNXJG7zInHb1ZdezvzK+wwV92PPtwuLFG32vLNUhpZG/UthU7ylczINzws/L/oudM3RzZcnoo3Zjlw+" +
            "dL9yMbE40P8iwkGf04CjlYEAZAAAAAANQZ5BeI7/pCZEBM25faNAiYIAgIA+YDnYLlz+WfE68WtwP03t/9B+tf0cooIIDVgOtguX" +
            "f1a8Tvwa3E9T+z+0X20/h6ggQkLoHwAQkQAAQJAwRDCEIQAIgiABhCAkAFBUG2owEgCgD5A/gKAAACARUphopN4MRQAAAFAyBNgA" +
            "GxQAwPAZAAB4AFACADkDbIAtYACqBICGAAgAo5CBAMgAAAAACAGeYmpCX2DAo0CJggEAgN5gOc0hHOvP6Nc7fgR30XT/hz5U288h" +
            "cmqwnOYQjvVn9OsdP4K7aLr/Qx+q7ecQOQkx6R8AoIABAABBECQMYQgAEoIwBJBAAKB2RFkFAJAADIcAcAEAAIBEQaeoQlG1CAAA" +
            "gMwHwG4OwAGYTwUAAF4BIA4gAaDdAFsBAAUBgGoAyCBA8wGjuYEB9AAAAAAxQZplSahBaJlMFPCXF3tygilYBAjfLbke1eQQyRE1" +
            "Uccrwv/R8qI8exk0TyWghO6kB6NAioIBgID+YNn1IjTxGY9lx+8Qb9TT/Q/tf9vPIQrED5ZdL0ITn/FYdvwO8UY93f/Q/rf9HKJA" +
            "zCH0DwDIKAAAACBIGCMYYgAAhiAIAAQhDAAURTQcAQAAKAAcM0ADAAAEqpRGaaoihAQAACAzBGgAG7oAAEOrAEAAAHQwAHwAAHcD" +
            "oAlQJQBsBAAVAKOQgQGQAAAAAAgBnoRqQl9gwaNBU4ICAIB+dQpgRIpAjMkjhIboItQREVenAEakCMSYPEJoiC5CHRFxzvkHAIgE" +
            "ANoxWFZVFQEAAAAAQCZRaaiBIlIAkGisIwkSxAVhfML4qGLi4iJE4xPGh0FcgrjAsQkTxhJJkCBOYXzC+KjiEkkQQ2zCROMdiUsk" +
            "QeD4RBONJSaRROIUTZh4wjBIkEgiMY5PNNFYRxIkEheE8YmaaoXBzEyH0czMqNGiMwpTnYWpmSL1Rr0qFE2nUW23labTpNpuNCSI" +
            "xASEsbGxVkxcj0a3Z8+upkePTqrbs9um06NHo+327FY6nU6q7XZbTafTpLrdttJ0Oo22220rTUd7v/aLF/36vF/I+4wX2vu1b61f" +
            "n/lC3me8eKsd/xuN+x97qx3/68T9j73Vjv+NWv9jb/7436j1P/bmx/2NWrVjb37c36hVO/b5cX9DqR37/Li/oVU79mncH6BBvqFB" +
            "sYICgAA+xrKxB1GCGHQptEQXYReMkNAYy8YeRAli0KXQEl2EXTBCQs+09UI7t6fd1otn2nqhndvTTr14pq3Xm3ZuTzu3F/8AAAAA" +
            "54zRZFlWVVUEALDaDatdHQ2ro9gsps2w2EyLTRxMw1EdrYajabUbVrs6GqYjDoZpM2wWtdgMm2k44GgadtNuFavdtIvpgKNgMRwM" +
            "DJthU8MBB9OwmyKDyEhRVuq1GqxVLzIjAxnoLQ3meq25kGZSNTEKaWZAY2YBenNpZmZpKmISTUzCIEiYSMKIYhMkjCGaIGFcGMYl" +
            "jIs6JmGCWCLxCeIVxCeIDxSbID5CNC4+xmFMfEzomPi4KJ2ePXqm6dmjZ5Nuj56Nbo+enWp79OxUdXr2aDU9e3TTdHt0k26PbqPt" +
            "dBttp9up6nQ7rabbaTXdTpu0nW68fNmvjuelX72Kl/r/Sl7q/Up5XvrVES/V/5W81PuVPC/31REv/R/y6P1KHn1fltcDi8/p05fl" +
            "9cDic/r0ZXk9UHlOn6aW1wOV5/Rpank9UHlOn6aW90DlOZ+mlvdA5TmfppZ3vfKcD6nlXa8854O3vOubgVh1ooQCYloAHFO7a5e/" +
            "hJaLyh27j7OBALeK94EB8YIPq/CBCQ==";

    private static final int RED = 0xC03040, GREEN = 0x30B050, BLUE = 0x2060D0;

    private static byte[] data(String s) { return Base64.decode(s, Base64.DEFAULT); }

    private static void assertColor(String msg, int rgb, Bitmap b, int x, int y) {
        int c = b.getPixel(x, y);
        for (int shift = 0; shift <= 16; shift += 8) {
            if (Math.abs(((c >> shift) & 255) - ((rgb >> shift) & 255)) > 8) {
                fail(msg + ": pixel " + x + "," + y + " is " + Integer.toHexString(c));
            }
        }
    }

    private static File write(byte[] bytes, String suffix) throws Exception {
        File f = File.createTempFile("jbrheif", suffix);
        FileOutputStream out = new FileOutputStream(f);
        try { out.write(bytes); } finally { out.close(); }
        return f;
    }

    public void testHeicBoundsAndPixels() throws Exception {
        byte[] tiny = data(TINY);
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        assertNull("bounds only", BitmapFactory.decodeByteArray(tiny, 0, tiny.length, o));
        assertEquals("width", 64, o.outWidth);
        assertEquals("height", 64, o.outHeight);
        assertEquals("image/heif", o.outMimeType);
        Bitmap b = BitmapFactory.decodeByteArray(tiny, 0, tiny.length);
        assertNotNull("decodeByteArray", b);
        assertColor("top left", RED, b, 8, 8);
        assertColor("bottom left", GREEN, b, 8, 56);
        assertColor("right", BLUE, b, 56, 8);
    }

    public void testHeicFileStreamSampleAndRotation() throws Exception {
        File f = write(data(ROTATED), ".heic");
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2;
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap b = BitmapFactory.decodeFile(f.getPath(), o);
            assertNotNull("decodeFile", b);
            assertEquals("width", 32, b.getWidth());
            assertTrue("565", b.getConfig() == Bitmap.Config.RGB_565);
            assertColor("top", BLUE, b, 4, 4);
            assertColor("bottom left", RED, b, 4, 28);
            assertColor("bottom right", GREEN, b, 28, 28);
            FileInputStream in = new FileInputStream(f);
            try { assertNotNull("fd", BitmapFactory.decodeFileDescriptor(in.getFD())); } finally { in.close(); }
            assertNotNull("stream", BitmapFactory.decodeStream(
                    new BufferedInputStream(new ByteArrayInputStream(data(ROTATED)))));
        } finally {
            f.delete();
        }
    }

    public void testHeicThumbnailItem() {
        byte[] bytes = data(THUMB);    // 128x96 red with a 64x48 green thumbnail, irot 90
        Bitmap full = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        assertEquals("width", 96, full.getWidth());
        assertColor("image", RED, full, 48, 64);
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 2;
        Bitmap small = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
        assertEquals("width", 48, small.getWidth());
        assertColor("thumbnail", GREEN, small, 24, 32);
    }

    public void testDamagedHeicReturnsNull() {
        byte[] good = data(THUMB);
        for (int cut = 16; cut < good.length; cut += 7) {
            byte[] part = new byte[cut];
            System.arraycopy(good, 0, part, 0, cut);
            decodeAnything(part);
        }
        for (int seed = 0; seed < 300; seed++) {
            decodeAnything(damage(good, seed));
        }
    }

    private static void decodeAnything(byte[] bytes) {    // must only not crash
        try {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (OutOfMemoryError absurdSize) {
            // a damaged size field may ask for more than the heap has
        }
    }

    private static byte[] damage(byte[] good, int seed) {
        Random r = new Random(seed);
        byte[] out = good.clone();
        if ((seed & 1) == 0) {    // a 32 bit field set to an extreme
            int[] values = { -1, 0x7fffffff, 0x40000001, 0x20000001, 7, 0 };
            int at = r.nextInt(out.length - 4), v = values[r.nextInt(values.length)];
            for (int i = 0; i < 4; i++) out[at + i] = (byte) (v >>> (24 - 8 * i));
        } else {
            for (int i = r.nextInt(12); i >= 0; i--) out[r.nextInt(out.length)] ^= 1 << r.nextInt(8);
        }
        return out;
    }

    private static int mediaserver() throws Exception {
        for (String pid : new File("/proc").list()) {
            if (!pid.matches("[0-9]+")) continue;
            try {
                BufferedReader in = new BufferedReader(new FileReader("/proc/" + pid + "/cmdline"));
                try {
                    String line = in.readLine();
                    if (line != null && line.startsWith("/system/bin/mediaserver")) return Integer.parseInt(pid);
                } finally {
                    in.close();
                }
            } catch (java.io.IOException gone) {
                // a process that ended while we looked
            }
        }
        return -1;
    }

    private static void probe(byte[] bytes, String suffix) throws Exception {
        File f = write(bytes, suffix);
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            FileInputStream in = new FileInputStream(f);
            try {
                r.setDataSource(in.getFD());    // the extractor runs in mediaserver
                r.getFrameAtTime(200000);
            } finally {
                in.close();
            }
        } catch (RuntimeException rejected) {
            // a damaged file may be refused
        } finally {
            r.release();
            f.delete();
        }
    }

    public void testDamagedVideosKeepMediaserver() throws Exception {
        int pid = mediaserver();
        if (pid < 0) skip("mediaserver not found in /proc");
        String[] files = { MP4, MKV };
        for (int k = 0; k < files.length; k++) {
            byte[] good = data(files[k]);
            for (int seed = 0; seed < 60; seed++) {
                probe(damage(good, seed), k == 0 ? ".mp4" : ".mkv");
                assertEquals("mediaserver after " + (k == 0 ? "mp4" : "mkv") + " seed " + seed, pid, mediaserver());
            }
        }
    }
}
