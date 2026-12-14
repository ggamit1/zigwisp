"""Build Android vector resources and the standalone SVG from the same logo."""
from pathlib import Path
root = Path(__file__).resolve().parents[1]
res = root/'app/src/main/res'
brand = root/'output/zigwisp'
brand.mkdir(exist_ok=True, parents=True)

gradient = ['#02B2FF','#2465F8','#5831E9']
background = [
    ('#FFFFFF',.075,'M0,0 H108 V15 Q46,4 0,64 Z'),
    ('#190988',.12,'M0,105 Q39,67 108,49 V108 H0 Z'),
    ('#9D6CFF',.32,'M25,108 Q57,79 108,72 V108 Z')
]
# The letter and the tip fit in the adaptive launcher's central safe area.
letter='M38,31 H68 C76,31 79,40 73,46 L46,66 H64 V76 H36 C28,76 25,67 31,61 L58,41 H38 A5,5 0,0 1,38 31 Z'
tip='M60,61 Q59.5,57.8 62.5,59.2 L79,69 Q82,71 79,73 L62.5,82.8 Q59.5,84.2 60,81 L62,71 Z'
star='M34.3,44 Q34.9,42.6 35.5,44 Q36.5,48.1 40.5,49 Q41.9,49.6 40.5,50.2 Q36.5,51.2 35.5,55.2 Q34.9,56.6 34.3,55.2 Q33.3,51.2 29.3,50.2 Q27.9,49.6 29.3,49 Q33.3,48.1 34.3,44 Z'
fg=[('#FFFFFF',1,letter),('#60FFDB',1,tip),('#60FFDB',1,star)]
def paths(items):
    return ''.join(f'    <path android:fillColor="{color}" android:fillAlpha="{alpha}" android:pathData="{data}"/>\n' for color,alpha,data in items)
def vector(name,content):
    (res/'drawable'/f'{name}.xml').write_text('''<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt" android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
'''+content+'</vector>\n')
vector('ic_launcher',paths(fg))
vector('zigwisp_background',f'''    <path android:pathData="M0,0H108V108H0Z">
        <aapt:attr name="android:fillColor">
            <gradient android:type="linear" android:startX="24" android:startY="16"
                android:endX="79" android:endY="96" android:startColor="{gradient[0]}"
                android:centerColor="{gradient[1]}" android:endColor="{gradient[2]}"/>
        </aapt:attr>
    </path>
'''+paths(background))
for api in (26,33):
    file=res/f'mipmap-anydpi-v{api}'/'ic_launcher.xml'
    file.parent.mkdir(exist_ok=True)
    mono='    <monochrome android:drawable="@drawable/ic_launcher"/>\n' if api==33 else ''
    file.write_text('''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/zigwisp_background"/>
    <foreground android:drawable="@drawable/ic_launcher"/>
'''+mono+'</adaptive-icon>\n')
svg='''<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="18 18 72 72">
  <title>Zigwisp</title>
  <defs>
    <linearGradient id="blue" gradientUnits="userSpaceOnUse" x1="24" y1="16" x2="79" y2="96">
'''
for stop,color in zip([0,.5,1],gradient):svg+=f'      <stop offset="{stop}" stop-color="{color}"/>\n'
svg+='''    </linearGradient>
    <clipPath id="mask"><rect x="18" y="18" width="72" height="72" rx="17"/></clipPath>
  </defs>
  <g clip-path="url(#mask)">
    <rect width="108" height="108" fill="url(#blue)"/>
'''
for color,alpha,d in background+fg:svg+=f'    <path fill="{color}" opacity="{alpha}" d="{d}"/>\n'
(brand/'Zigwisp.svg').write_text(svg+'  </g>\n</svg>\n')
