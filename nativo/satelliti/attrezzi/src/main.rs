//! Passi della creazione di Nightfalls GPS che symdev offre solo come libreria. Li usa ../crea.sh.
use std::{env, fs, path::Path, time::{Duration, SystemTime}};

use symdev_elf2e32::{E32DefFile, E32Dso, E32Export, E32ExportKind, E32Exports, ElfImage, ImportStubs};
use symdev_makekeys::SelfSignedDsa;
use symdev_mif::{MifDepth, MifFile, MifIcon, SvgElement, Svgb};
use symdev_sis::{SisDate, SisDateTime, SisPkgFile, SisTime, SisUnsigned, SisUnsignedSpec};

type Esito = Result<(), Box<dyn std::error::Error>>;

/// Libreria d'importazione da un elenco di ordinali pubblicato da Symbian.
fn dso(def: &str, linkas: &str, out: &str) -> Esito {
    let entries = E32DefFile::parse(&fs::read_to_string(def)?)?
        .entries
        .into_iter()
        .map(|e| E32Export {
            name: e.name,
            ordinal: e.ordinal,
            address: 0,
            kind: e.data_size.map_or(E32ExportKind::Function, E32ExportKind::Data),
            absent: e.absent,
            new: false,
            comment: None,
        })
        .collect();
    let soname = Path::new(out).file_name().unwrap().to_str().unwrap();
    fs::write(out, E32Dso { soname, linkas, exports: &E32Exports { entries } }.bytes()?)?;
    Ok(())
}

/// Scrive i rimandi alle funzioni importate e ne stampa i nomi.
fn rimandi(elf: &str, out: &str) -> Esito {
    let s = ImportStubs::from_first_link(&ElfImage::parse(fs::read(elf)?)?)?;
    fs::write(out, s.object())?;
    for f in s.functions() {
        println!("{f}");
    }
    Ok(())
}

fn icona(svg: &str, out: &str) -> Esito {
    let radice = SvgElement::parse(&fs::read_to_string(svg)?)?;
    let dati = Svgb::new(Svgb::MIFCONV_VERSION)?.encode(&radice)?;
    fs::write(out, MifFile::new(vec![MifIcon::svg("icona.svg", dati)]).bytes()?)?;
    Ok(())
}

fn chiavi(chiave: &str, certificato: &str) -> Esito {
    let k = SelfSignedDsa::generate_for(
        "CN=Nightfalls,O=Nightfalls",
        SystemTime::UNIX_EPOCH + Duration::from_secs(1_230_768_000), // 1 gennaio 2009
    )?;
    fs::write(chiave, k.key_pem())?;
    fs::write(certificato, k.cert_pem())?;
    Ok(())
}

fn sis(d: &str, versione: &str, data: &str, chiave: &str, certificato: &str, out: &str) -> Esito {
    let n = |s: &str| s.split('.').map(|x| x.parse::<u32>()).collect::<Result<Vec<_>, _>>();
    let (v, g) = (n(versione)?, n(data)?);
    let leggi = |f: &str| fs::read(Path::new(d).join(f));
    let (exe, reg, loc, mif) = (
        leggi("nightfallsgps.exe")?,
        leggi("nightfallsgps_reg.rsc")?,
        leggi("nightfallsgps.rsc")?,
        leggi("nightfallsgps_aif.mif")?,
    );
    let registrazione = SisPkgFile::reg_rsc_dest("nightfallsgps");
    let bytes = SisUnsigned::encode_signed(
        &SisUnsignedSpec {
            name: "Nightfalls GPS",
            exe_name: "nightfallsgps",
            uid3: 0xe4f1_9a27,
            version: (v[0], v[1], v[2]),
            vendor: "Nightfalls",
            vendor_localized: "Nightfalls",
            exe: &exe,
            capabilities: &["Location".to_string()],
            datetime: SisDateTime::new(
                SisDate::new(g[0].try_into()?, g[1].try_into()?, g[2].try_into()?),
                SisTime::new(12, 0, 0),
            ),
            files: &[
                SisPkgFile { dest: "!:\\resource\\apps\\nightfallsgps.rsc", data: &loc },
                SisPkgFile { dest: "!:\\resource\\apps\\nightfallsgps_aif.mif", data: &mif },
                SisPkgFile { dest: &registrazione, data: &reg },
            ],
        },
        &fs::read(chiave)?,
        &fs::read(certificato)?,
        "",
    )?;
    fs::write(out, bytes)?;
    Ok(())
}

/// Tutti i disegni di un tema, nell'ordine scritto dal compilatore dei temi: una riga «-c16,8 disegno.svg».
fn mif(elenco: &str, out: &str) -> Esito {
    let cartella = Path::new(elenco).parent().unwrap();
    let (mut icone, mut errori) = (Vec::new(), 0);
    for riga in fs::read_to_string(elenco)?.lines() {
        let Some((colori, nome)) = riga.split_once(' ') else { continue };
        let nome = nome.trim().trim_start_matches("./");
        let testo = fs::read_to_string(cartella.join(nome))?;
        let dati = match SvgElement::parse(&testo).and_then(|r| Svgb::new(Svgb::MIFCONV_VERSION)?.encode(&r)) {
            Ok(d) => d,
            Err(e) => {
                eprintln!("{nome}: {e}");
                errori += 1;
                continue;
            }
        };
        icone.push(MifIcon::svg_at(nome, dati, &MifDepth::parse(colori.trim_start_matches('-'))?, false));
    }
    if errori > 0 {
        return Err(format!("{errori} disegni non validi").into());
    }
    println!("{} disegni", icone.len());
    fs::write(out, MifFile::new(icone).bytes()?)?;
    Ok(())
}

/// Pacchetto firmato con file qualsiasi: ogni voce e' «file=destinazione». Un programma, se c'e', e' il primo.
fn pacco(nome: &str, uid: &str, versione: &str, data: &str, chiave: &str, certificato: &str, out: &str, voci: &[&str]) -> Esito {
    let n = |s: &str| s.split('.').map(|x| x.parse::<u32>()).collect::<Result<Vec<_>, _>>();
    let (v, g) = (n(versione)?, n(data)?);
    let mut file = Vec::new();
    for x in voci {
        let (f, d) = x.split_once('=').ok_or("manca la destinazione")?;
        file.push((fs::read(f)?, d));
    }
    let exe = match file.first() {
        Some((_, d)) if d.ends_with(".exe") => Some(file.remove(0)),
        _ => None,
    };
    let gambo = exe.as_ref().map_or("", |(_, d)| d.rsplit('\\').next().unwrap().trim_end_matches(".exe"));
    let altri: Vec<_> = file.iter().map(|(b, d)| SisPkgFile { dest: d, data: b }).collect();
    let bytes = SisUnsigned::encode_signed(
        &SisUnsignedSpec {
            name: nome,
            exe_name: gambo,
            uid3: u32::from_str_radix(uid.trim_start_matches("0x"), 16)?,
            version: (v[0], v[1], v[2]),
            vendor: "Nightfalls",
            vendor_localized: "Nightfalls",
            exe: exe.as_ref().map_or(&[], |(b, _)| b),
            capabilities: &[],
            datetime: SisDateTime::new(
                SisDate::new(g[0].try_into()?, g[1].try_into()?, g[2].try_into()?),
                SisTime::new(12, 0, 0),
            ),
            files: &altri,
        },
        &fs::read(chiave)?,
        &fs::read(certificato)?,
        "",
    )?;
    fs::write(out, bytes)?;
    Ok(())
}

fn main() -> Esito {
    let a: Vec<String> = env::args().skip(1).collect();
    match a.iter().map(String::as_str).collect::<Vec<_>>()[..] {
        ["dso", def, linkas, out] => dso(def, linkas, out),
        ["rimandi", elf, out] => rimandi(elf, out),
        ["icona", d, out] => icona(d, out),
        ["chiavi", k, c] => chiavi(k, c),
        ["sis", d, v, data, k, c, out] => sis(d, v, data, k, c, out),
        ["mif", e, out] => mif(e, out),
        // Un'immagine nera di un punto: il tema nomina un file .mbm ma i suoi disegni sono tutti nel .mif.
        ["mbm", out] => {
            use symdev_mbm::{BmpImage, MbmBitmap, MbmDepth, MbmFile};
            let punto = BmpImage { width: 1, height: 1, pixels: vec![(0, 0, 0)], x_pels_per_metre: 0, y_pels_per_metre: 0 };
            fs::write(out, MbmFile::new(vec![MbmBitmap::compile(&punto, MbmDepth::Colour16)]).bytes()?)?;
            Ok(())
        }
        ["pacco", nome, uid, v, data, k, c, out, ref voci @ ..] => pacco(nome, uid, v, data, k, c, out, voci),
        _ => Err("comando sconosciuto".into()),
    }
}
