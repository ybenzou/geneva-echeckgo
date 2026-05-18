# eCheckGo Web (Local)

Opening `index.html` directly shows a `file:///` URL. To display a normal website URL, run a local static server.

## Option A (Python)
From `jjweb` folder:
```
python -m http.server 8080
```
Then open:
```
http://localhost:8080/
```

## Option B (Node)
From `jjweb` folder:
```
npx serve . -l 8080
```
Then open:
```
http://localhost:8080/
```
