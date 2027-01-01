"""I segni (icone) di Nightfalls su una griglia 24x24: li usano il tema e Menu Nightfalls.
Le curve diventano solo M, L e C assolute, perche' il disegnatore SVG del Nokia non conosce gli archi."""
import svgelements as se

def cerchio(x, y, r): return f'M{x-r} {y}a{r} {r} 0 1 0 {2*r} 0a{r} {r} 0 1 0 {-2*r} 0z'
C = cerchio
SEGNI = {
 'telefono': 'M6 3h4l2 5-2.500 2a11 11 0 0 0 4.500 4.500l2-2.500 5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 4 5a2 2 0 0 1 2-2z',
 'messaggi': 'M3 5h18v14H3zM3 6l9 7 9-7',
 'contatti': 'M5 3h14v18H5zM3 7h3M3 12h3M3 17h3'+C(12.5,9.5,2.3)+'M8.500 17a4 4 0 0 1 8 0',
 'fotocamera': 'M3 7h4l2-3h6l2 3h4v13H3z'+C(12,13,4),
 'lampione': 'M4 21V9a5 5 0 0 1 5-5h4M12 3h6l1 3h-7zM13 8h5l3 13H10z',
 'galleria': 'M3 4h18v16H3zM3 17l5-6 4 4 3-3 6 5'+C(16.5,8.5,1.3),
 'musica': 'M9 18V5l11-2v13'+C(6.5,18,2.5)+C(17.5,16,2.5),
 'radio': 'M3 9h18v11H3zM7 9l10-6'+C(8,14.5,2.5)+'M14 13h4M14 16h4',
 'video': 'M3 6h12v12H3zM15 10l6-3v10l-6-3z',
 'pellicola': 'M4 3h16v18H4zM8 3v18M16 3v18M4 8h4M4 12h4M4 16h4M16 8h4M16 12h4M16 16h4M8 12h8',
 'tv': 'M3 8h18v12H3zM8 3l4 5 4-5',
 'web': C(12,12,9)+'M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18',
 'negozio': 'M5 8h14l1 13H4zM9 8V6a3 3 0 0 1 6 0v2',
 'mappa': 'M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2zM9 4v14M15 6v14',
 'posizione': 'M12 22c5-6 7-9 7-12.500a7 7 0 1 0-14 0C5 13 7 16 12 22z'+C(12,9.5,2.6),
 'bussola': C(12,12,9)+'M15.500 8.500l-2 5-5 2 2-5z',
 'calendario': 'M4 5h16v16H4zM4 10h16M8 3v4M16 3v4M8 14h2M14 14h2M8 17.500h2M14 17.500h2',
 'orologio': C(12,12,9)+'M12 7v5l4 2',
 'note': 'M5 3h14v18H5zM8 8h8M8 12h8M8 16h5',
 'attivita': 'M4 6l2 2 3-4M4 16l2 2 3-4M12 6h8M12 16h8',
 'calcolatrice': 'M5 3h14v18H5zM8 7h8M8 12h1M12 12h1M15.500 12h.500M8 16h1M12 16h1M15.500 16h.500',
 'convertitore': 'M4 8h15l-4-4M20 16H5l4 4',
 'registratore': 'M9 5a3 3 0 0 1 6 0v6a3 3 0 0 1-6 0zM5 11a7 7 0 0 0 14 0M12 18v3M8 21h8',
 'impostazioni': 'M4 7h9M17 7h3M4 17h3M11 17h9'+C(15,7,2)+C(9,17,2),
 'chiave': 'M14.500 6.500a4.500 4.500 0 0 0-6 5.500L3 17.500 6.500 21l5.500-5.500a4.500 4.500 0 0 0 5.500-6L14.500 12.500 11.500 9.500z',
 'file': 'M3 6h7l2 3h9v11H3z',
 'app': 'M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z',
 'giochi': 'M7 8h10a5 5 0 0 1 0 10l-3-3h-4l-3 3A5 5 0 0 1 7 8zM8 11v3M6.500 12.500h3M16 12.500h.500',
 'scarica': 'M12 3v12M7 10l5 5 5-5M4 20h16',
 'aggiorna': 'M20 12a8 8 0 0 1-14.500 4.500M4 12a8 8 0 0 1 14.500-4.500M19 3v5h-5M5 21v-5h5',
 'bluetooth': 'M6 7l12 10-6 5V2l6 5L6 17',
 'usb': 'M12 21V4M9 7l3-4 3 4M12 17l-5-3v-3M12 14l5-3V8'+C(7,9.5,1.4),
 'wifi': 'M3 9a13 13 0 0 1 18 0M6 13a8.500 8.500 0 0 1 12 0M9.200 16.500a4 4 0 0 1 5.600 0M12 20h.200',
 'registro': 'M4 9h13l-4-4M20 15H7l4 4',
 'email': C(12,12,3.5)+'M15.500 8.500V13a2.500 2.500 0 0 0 5 0v-1a8.500 8.500 0 1 0-3.500 7',
 'chat': 'M3 4h18v13h-9l-5 4v-4H3z',
 'aiuto': C(12,12,9)+'M9 9.500a3 3 0 1 1 3.500 3L12 14M12 17h.200',
 'cerca': C(10.5,10.5,6.5)+'M15.500 15.500L21 21',
 'aspetto': 'M12 3a9 9 0 1 0 0 18c2 0 2-1.500 1.500-2.500-1-2 .500-3.500 2.500-3.500h2a3 3 0 0 0 3-3c0-5-4-9-9-9zM7.500 12h.200M9.500 7.500h.200M14.500 7.500h.200',
 'sim': 'M6 3h8l4 4v14H6zM9 11h6v6H9z',
 'scheda': 'M7 3h11v18H6V8l3-3zM10 6v3M13 6v3M16 6v3',
 'lucchetto': 'M5 10h14v11H5zM8 10V7a4 4 0 0 1 8 0v3M12 14v3',
 'profili': 'M3 9v6h4l5 5V4L7 9zM15.500 9a4.500 4.500 0 0 1 0 6M18.500 6a9 9 0 0 1 0 12',
 'info': C(12,12,9)+'M12 11v6M12 7.500h.200',
 'telefonino': 'M7 2h10v20H7zM11 19h2',
 'documento': 'M5 3h9l5 5v13H5zM14 3v5h5M8 13h8M8 17h8',
 'tabella': 'M3 5h18v14H3zM3 10h18M3 14.500h18M9 5v14',
 'presentazione': 'M3 4h18v11H3zM12 15v6M8 21l4-3 4 3M7 11l3-3 3 2 4-3',
 'stampa': 'M7 8V3h10v5M4 8h16v9h-3M7 17H4M7 14h10v7H7z',
 'fax': 'M4 9h16v11H4zM8 9V3h8v6M8 13h3M8 16h3M15 13h1M15 16h1',
 'segnale': 'M12 21V11M8 21h8'+C(12,8,2)+'M7.500 12a6 6 0 0 1 0-8M16.500 4a6 6 0 0 1 0 8',
 'satellite': 'M9.500 9.500l5 5 -2.500 2.500 -5 -5zM10.500 8.500l-4-4-3.500 3.500 4 4M15.500 13.500l4 4-3.500 3.500-4-4M12 12l3-3M16 5a3.500 3.500 0 0 1 3.500 3.500M16 2a6.500 6.500 0 0 1 6.500 6.500',
 'stella': 'M12 3l2.700 6 6.300.600-4.800 4.300 1.500 6.600L12 17l-5.700 3.500 1.500-6.600L3 9.600 9.300 9z',
 'casa': 'M4 11l8-7 8 7v9H4z',
 'internet': 'M4 14a4 4 0 0 1 1-7.900A7 7 0 0 1 18.500 8 3.500 3.500 0 0 1 19 15M12 11v10M8.500 17.500L12 21l3.500-3.500',
 'persone': C(9,8,3)+'M3 20a6 6 0 0 1 12 0M15 5.500a3 3 0 0 1 0 5.500M17 14.500a6 6 0 0 1 4 5.500',
 'libro': 'M12 6c-3-2-6-2-9-1v14c3-1 6-1 9 1 3-2 6-2 9-1V5c-3-1-6-1-9 1zM12 6v14',
 'altro': C(5.5,12,1.3)+C(12,12,1.3)+C(18.5,12,1.3),
 'indietro': 'M15 5l-7 7 7 7',
 'batteria': 'M3 7h16v10H3zM19 10h2v4h-2zM6 10v4M9.500 10v4M13 10v4',
 'giu': 'M5 9l7 7 7-7',
 'su': 'M5 15l7-7 7 7',
}

# Il lampione del logo, pieno, su una griglia 88x88.
LAMPIONE = ('M16 80 L16 65 L18 65 L18 28 C18 20 23 15 31 15 L41 15 L41 14 L60 14 L63 19 L41 19 L31 19 C25 19 22 22 22 28 L22 65 L23 65 L23 80 Z',
            'M46 22 L59 22 L72 80 L34 80 Z')

def traccia(nome, scala=1.0, dx=0.0, dy=0.0):
    """Il segno come percorso con sole M, L, C, Z assolute."""
    p = se.Path(SEGNI[nome]) * se.Matrix(scala, 0, 0, scala, dx, dy)
    p.reify()
    f = lambda q: f'{q.x:.2f} {q.y:.2f}'
    o = []
    for s in p:
        if isinstance(s, se.Move): o.append('M' + f(s.end))
        elif isinstance(s, se.Close): o.append('Z')
        elif isinstance(s, se.Line): o.append('L' + f(s.end))
        elif isinstance(s, se.CubicBezier): o.append(f'C{f(s.control1)} {f(s.control2)} {f(s.end)}')
        elif isinstance(s, se.QuadraticBezier):
            a, q, b = s.start, s.control, s.end
            o.append(f'C{f(a+(q-a)*2/3)} {f(b+(q-b)*2/3)} {f(b)}')
        elif isinstance(s, se.Arc):
            for c in s.as_cubic_curves(): o.append(f'C{f(c.control1)} {f(c.control2)} {f(c.end)}')
    return ' '.join(o)

# Le applicazioni del Nokia: identificatore, segno. Dai sorgenti pubblicati di S60 (tema e menu).
APP = {
 0x101f4cd2:'app',0x10005951:'bluetooth',0x10005901:'calendario',0x101f4668:'convertitore',0x10005234:'aiuto',
 0x101f4673:'chat',0x1000594d:'segnale',0x101f4cd5:'registro',0x100058c5:'messaggi',0x100058f8:'profili',
 0x10005907:'note',0x101f4cce:'contatti',0x100058ec:'impostazioni',0x101f4cf6:'sim',0x100058f5:'registratore',
 0x10005900:'attivita',0x100058ca:'registratore',0x10005903:'orologio',0x10008d39:'web',0x1020724d:'web',
 0x10005a22:'info',0x101f8512:'scarica',0x101f875a:'scarica',0x101f4cd3:'segnale',0x101f84d0:'wifi',
 0x101f6de5:'telefonino',0x1000594e:'fax',0x101f84eb:'file',0x101f4d8f:'galleria',0x101f8599:'galleria',
 0x101f4666:'scheda',0x10005a32:'aspetto',0x101f4ce0:'sim',0x101f4cf0:'sim',0x101f6de4:'aggiorna',
 0x10005955:'telefono',0x101f8555:'registratore',0x101f79b6:'lucchetto',0x101f857a:'fotocamera',0x101f4d91:'posizione',
 0x101f85a2:'posizione',0x100058bc:'messaggi',0x100058bd:'messaggi',0x101ffa86:'fotocamera',0x1000593f:'fotocamera',
 0x101f85a0:'bussola',0x10005902:'calcolatrice',0x101f8681:'video',0x101f85c7:'lucchetto',0x101fd64c:'casa',
 0x102750f0:'casa',0x100058b3:'telefono',0x101f9cfe:'libro',0x101f93fe:'libro',0x10008d5e:'stella',0x1000590b:'stella',
 0x1000590a:'telefono',0x10003a64:'documento',0x100057cf:'presentazione',0x10003a7d:'tabella',0x102072c3:'musica',
 0x10207a89:'radio',0x101ff976:'radio',0x10281893:'tv',0x10202871:'telefono',0x102068e2:'usb',0x1020745b:'messaggi',
 0x101f4cd6:'email',0x100058de:'messaggi',0x101f8701:'documento',0x101fd63d:'persone',0x102010da:'telefono',
 0x10207428:'aggiorna',0x100058cc:'musica',0x200009ee:'galleria',0x20001f63:'mappa',0x102750e2:'pellicola',
 0xe4f19a27:'lampione',0xe4f19a29:'app',
}
