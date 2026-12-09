# GraphicEditor

Графічний редактор на Java (Swing) з сервіс-орієнтованою архітектурою та збереженням проєктів у SQLite.

## Шаблони проєктування
- **Bridge** — `format/` (експортери ↔ формати зображень)
- **Proxy**, **Prototype** — `model/` (LayerProxy, клонування шарів)
- **Decorator** — `effects/` (ефекти над растровим зображенням)
- **Flyweight** — `style/` (StyleFactory, спільні стилі малювання)

## Збирання та запуск
```
mvn package
java -jar target/graphic-editor-1.0-SNAPSHOT-jar-with-dependencies.jar
```

## Тести
```
mvn test
```
