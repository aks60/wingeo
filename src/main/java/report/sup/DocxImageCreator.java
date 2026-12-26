package report.sup;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

//ии напиши код на jave как внедрить рисунок в формат docx без библиотек
public class DocxImageCreator {

    public static void main(String[] args) {
        String imagePath = "image.png"; // ѕуть к вашей картинке (PNG или JPEG)
        String outputDocx = "result.docx"; // »тоговый файл Word

        try {
            createDocxWithImage(imagePath, outputDocx);
            System.out.println("‘айл успешно создан: " + outputDocx);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void createDocxWithImage(String imagePath, String outputDocxPath) throws IOException {
        Path imgFile = Paths.get(imagePath);
        byte[] imageBytes = Files.readAllBytes(imgFile);

        // ќпредел€ем расширение и MIME-тип
        String fileName = imgFile.getFileName().toString().toLowerCase();
        String ext = fileName.endsWith(".jpg") || fileName.endsWith(".jpeg") ? "jpeg" : "png";
        String contentType = "image/" + ext;
        String internalImageName = "image1." + ext;

        // –азмеры картинки в EMU (English Metric Units): 1 пиксель ? 9525 EMU.
        // «десь задан размер примерно 300x200 пикселей.
        long widthEmu = 300L * 9525L;
        long heightEmu = 200L * 9525L;

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outputDocxPath))) {
            // 1. [Content_Types].xml Ч описывает типы файлов внутри архива
            String contentTypes = """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Types xmlns="http://openxmlformats.org">
                        <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                        <Default Extension="xml" ContentType="application/xml"/>
                        <Default Extension="%s" ContentType="%s"/>
                        <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                    </Types>
                    """.formatted(ext, contentType);
            addTextEntry(zos, "[Content_Types].xml", contentTypes);

            // 2. _rels/.rels Ч корневые св€зи (указывает, где лежит главный документ)
            String rootRels = """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://openxmlformats.org">
                        <Relationship Id="rId1" Type="http://openxmlformats.org" Target="word/document.xml"/>
                    </Relationships>
                    """;
            addTextEntry(zos, "_rels/.rels", rootRels);

            // 3. word/_rels/document.xml.rels Ч св€зывает ID "rId2" с файлом картинки
            String docRels = """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://openxmlformats.org">
                        <Relationship Id="rId2" Type="http://openxmlformats.org" Target="media/%s"/>
                    </Relationships>
                    """.formatted(internalImageName);
            addTextEntry(zos, "word/_rels/document.xml.rels", docRels);

            // 4. word/media/image1.png Ч сам файл изображени€
            addBinaryEntry(zos, "word/media/" + internalImageName, imageBytes);

            // 5. word/document.xml Ч основной текст и разметка вставки рисунка
            String documentXml = """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <w:document xmlns:w="http://openxmlformats.org"
                                xmlns:wp="http://openxmlformats.org"
                                xmlns:a="http://openxmlformats.org"
                                xmlns:pic="http://openxmlformats.org"
                                xmlns:r="http://openxmlformats.org">
                        <w:body>
                            <w:p>
                                <w:r>
                                    <w:t>ѕример документа со встроенным изображением:</w:t>
                                </w:r>
                            </w:p>
                            <w:p>
                                <w:r>
                                    <w:drawing>
                                        <wp:inline distT="0" distB="0" distL="0" distR="0">
                                            <wp:extent cx="%d" cy="%d"/>
                                            <wp:docPr id="1" name="Picture 1"/>
                                            <a:graphic>
                                                <a:graphicData uri="http://openxmlformats.org">
                                                    <pic:pic>
                                                        <pic:nvPicPr>
                                                            <pic:cNvPr id="0" name="%s"/>
                                                            <pic:cNvPicPr/>
                                                        </pic:nvPicPr>
                                                        <pic:blipFill>
                                                            <a:blip r:embed="rId2"/>
                                                            <a:stretch>
                                                                <a:fillRect/>
                                                            </a:stretch>
                                                        </pic:blipFill>
                                                        <pic:spPr>
                                                            <a:xfrm>
                                                                <a:off x="0" y="0"/>
                                                                <a:ext cx="%d" cy="%d"/>
                                                            </a:xfrm>
                                                            <a:prstGeom prst="rect">
                                                                <a:avLst/>
                                                            </a:prstGeom>
                                                        </pic:spPr>
                                                    </pic:pic>
                                                </a:graphicData>
                                            </a:graphic>
                                        </wp:inline>
                                    </w:drawing>
                                </w:r>
                            </w:p>
                        </w:body>
                    </w:document>
                    """.formatted(widthEmu, heightEmu, internalImageName, widthEmu, heightEmu);
            addTextEntry(zos, "word/document.xml", documentXml);
        }
    }

    private static void addTextEntry(ZipOutputStream zos, String path, String content) throws IOException {
        addBinaryEntry(zos, path, content.getBytes(StandardCharsets.UTF_8));
    }

    private static void addBinaryEntry(ZipOutputStream zos, String path, byte[] data) throws IOException {
        ZipEntry entry = new ZipEntry(path);
        zos.putNextEntry(entry);
        zos.write(data);
        zos.closeEntry();
    }
}
