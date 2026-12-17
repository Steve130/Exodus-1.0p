import React, { useState } from 'react';
import { createRoot } from 'react-dom/client';
import { flushSync } from 'react-dom';

// Las vistas JSP entregan los datos y permisos de la solicitud actual.
// React organiza los controles sin cambiar las rutas ni los formularios del servidor.
const nombres = {class:'className', for:'htmlFor', tabindex:'tabIndex', colspan:'colSpan', rowspan:'rowSpan', maxlength:'maxLength', minlength:'minLength', autocomplete:'autoComplete', readonly:'readOnly', inputmode:'inputMode', autofocus:'autoFocus', novalidate:'noValidate', acceptcharset:'acceptCharset', srcset:'srcSet'};
const booleanos = new Set(['required','disabled','hidden','readonly','multiple','autofocus','novalidate','checked']);
function propiedades(nodo) {
  const props = {};
  for (const {name,value} of nodo.attributes) {
    if (name.startsWith('on') || name === 'selected' || name === 'style') continue;
    props[nombres[name] || name] = booleanos.has(name) ? true : value;
  }
  if (nodo.hasAttribute('style')) {
    props.style = {};
    for (const nombre of nodo.style) props.style[nombre.replace(/-([a-z])/g, (_, letra) => letra.toUpperCase())] = nodo.style.getPropertyValue(nombre);
  }
  return props;
}
function hijos(nodo) {
  return Array.from(nodo.childNodes).map((hijo, indice) => <Elemento key={indice} nodo={hijo}/>);
}
function CampoFormulario({nodo, cambios = {}}) {
  const props = {...propiedades(nodo), ...cambios};
  const etiqueta = nodo.localName;
  delete props.value;
  if (etiqueta === 'input' && ['checkbox','radio'].includes(nodo.type)) {
    delete props.checked;
    return <input {...props} defaultChecked={nodo.checked} value={nodo.value}/>;
  }
  if (etiqueta === 'input' && nodo.type === 'file') return <input {...props}/>;
  return React.createElement(etiqueta, {...props, defaultValue:nodo.value}, etiqueta === 'select' ? hijos(nodo) : undefined);
}
function GrupoClave({nodo}) {
  const [visible, cambiarVisible] = useState(false);
  const campo = nodo.querySelector('input');
  const boton = nodo.querySelector('button');
  return <div {...propiedades(nodo)}>
    <CampoFormulario nodo={campo} cambios={{type:visible ? 'text' : 'password'}}/>
    <button {...propiedades(boton)} hidden={false} aria-pressed={visible} onClick={() => cambiarVisible(!visible)}>{visible ? 'Ocultar' : 'Mostrar'}</button>
  </div>;
}
function BotonAccion({nodo}) { return <button {...propiedades(nodo)}>{hijos(nodo)}</button>; }
function MensajeValidacion({nodo}) { return React.createElement(nodo.localName, propiedades(nodo), hijos(nodo)); }
function IndicadorEstado({nodo}) { return React.createElement(nodo.localName, propiedades(nodo), hijos(nodo)); }
function TablaDatos({nodo}) {
  return <table {...propiedades(nodo)}>
    {nodo.tHead && <thead {...propiedades(nodo.tHead)}>{Array.from(nodo.tHead.rows).map((fila,i) => <tr key={i} {...propiedades(fila)}>{Array.from(fila.cells).map((celda,j) => <th key={j} {...propiedades(celda)}>{hijos(celda)}</th>)}</tr>)}</thead>}
    {Array.from(nodo.tBodies).map((cuerpo,i) => <tbody key={i} {...propiedades(cuerpo)}>{Array.from(cuerpo.rows).map((fila,j) => <tr key={j} {...propiedades(fila)}>{Array.from(fila.cells).map((celda,k) => <td key={k} {...propiedades(celda)}>{hijos(celda)}</td>)}</tr>)}</tbody>)}
  </table>;
}
function Formulario({nodo, children}) {
  const confirmacion = nodo.getAttribute('onsubmit');
  const mensaje = confirmacion?.match(/^return confirm\('([^']+)'\);?$/)?.[1];
  return <form {...propiedades(nodo)} onSubmit={evento => { if (mensaje && !window.confirm(mensaje)) evento.preventDefault(); }}>{children ?? hijos(nodo)}</form>;
}
// Los datos, las opciones y el token CSRF proceden del servidor.
function CamposOcultos({nodo}) {
  return Array.from(nodo.children).filter(campo => campo.matches('input[type=hidden]')).map((campo,i) => <CampoFormulario key={i} nodo={campo}/>);
}
function GrupoCampo({nodo}) { return <div {...propiedades(nodo)}>{hijos(nodo)}</div>; }
function Campos({nodo, orden}) {
  return orden.map(id => {
    const campo = nodo.querySelector(`[id="${id}"]`);
    const grupo = campo?.closest('.row.g-3 > div');
    return grupo ? <GrupoCampo key={id} nodo={grupo}/> : null;
  });
}
function FormularioEdicion({nodo, orden}) {
  const fila = nodo.querySelector('.row.g-3');
  return <Formulario nodo={nodo}>
    <CamposOcultos nodo={nodo}/>
    <div {...propiedades(fila)}><Campos nodo={nodo} orden={orden}/></div>
    {Array.from(nodo.children).filter(elemento => elemento !== fila && !elemento.matches('input[type=hidden]')).map((elemento,i) => <Elemento key={i} nodo={elemento}/>)}
  </Formulario>;
}
function FormularioAcceso({nodo}) { return <FormularioEdicion nodo={nodo} orden={['correo','clave']}/>; }
function FormularioProducto({nodo}) { return <FormularioEdicion nodo={nodo} orden={['codigo','nombre','categoria','proveedor','precio','cantidad','minimo']}/>; }
function FormularioUsuario({nodo}) { return <FormularioEdicion nodo={nodo} orden={['nombre','correo','rol','clave']}/>; }
function FormularioMovimiento({nodo}) {
  const [salida, cambiarSalida] = useState(false);
  const [stock, cambiarStock] = useState('');
  const fila = nodo.querySelector('.row.g-3');
  const producto = nodo.querySelector('#producto');
  const tipo = nodo.querySelector('#tipo');
  const motivo = nodo.querySelector('#motivo');
  const grupoProducto = producto.parentElement;
  const grupoTipo = tipo.parentElement;
  const grupoMotivo = nodo.querySelector('#campo-motivo');
  const grupoEntrada = nodo.querySelector('#ayuda-entrada');
  return <Formulario nodo={nodo}>
    <CamposOcultos nodo={nodo}/>
    <div {...propiedades(fila)}>
      <div {...propiedades(grupoProducto)}><Elemento nodo={grupoProducto.querySelector('label')}/><CampoFormulario nodo={producto} cambios={{onChange:e => cambiarStock(e.target.selectedOptions[0]?.dataset.stock ?? '')}}/><p className="note mt-1" id="stock-disponible" aria-live="polite">{stock === '' ? 'Selecciona un producto para consultar sus existencias.' : `Existencias disponibles: ${stock} unidades.`}</p></div>
      <div {...propiedades(grupoTipo)}><Elemento nodo={grupoTipo.querySelector('label')}/><CampoFormulario nodo={tipo} cambios={{onChange:e => cambiarSalida(e.target.value === 'SALIDA')}}/></div>
      <GrupoCampo nodo={nodo.querySelector('#cantidad').parentElement}/>
      <div {...propiedades(grupoMotivo)} hidden={!salida}><Elemento nodo={grupoMotivo.querySelector('label')}/><CampoFormulario key={String(salida)} nodo={motivo} cambios={{required:salida,disabled:!salida}}/><Elemento nodo={grupoMotivo.querySelector('p')}/></div>
      <div {...propiedades(grupoEntrada)} hidden={salida}>{hijos(grupoEntrada)}</div>
    </div>
    <Elemento nodo={nodo.querySelector('.actions')}/>
  </Formulario>;
}
function FormularioReporte({nodo}) { return <Formulario nodo={nodo}>{hijos(nodo)}</Formulario>; }
function FiltrosInventario({nodo}) { return <Formulario nodo={nodo}><Elemento nodo={nodo.querySelector('.filters')}/><Elemento nodo={nodo.querySelector('.inventory-filters')}/></Formulario>; }
function FiltrosAlertas({nodo}) { return <div {...propiedades(nodo)}>{Array.from(nodo.querySelectorAll('a')).map(enlace => <a key={enlace.href} {...propiedades(enlace)}>{enlace.textContent}</a>)}</div>; }
function FiltrosBitacora({nodo}) { return <Formulario nodo={nodo}>{hijos(nodo)}</Formulario>; }
function ConfiguracionRespaldo({nodo}) { return <Formulario nodo={nodo}><CamposOcultos nodo={nodo}/><Elemento nodo={nodo.querySelector('label')}/><CampoFormulario nodo={nodo.querySelector('#frecuencia')}/><BotonAccion nodo={nodo.querySelector('button')}/></Formulario>; }
function TablaInventario({nodo}) { return <TablaDatos nodo={nodo}/>; }
function TablaMovimientos({nodo}) { return <TablaDatos nodo={nodo}/>; }
function TablaAlertas({nodo}) { return <TablaDatos nodo={nodo}/>; }
function TablaUsuarios({nodo}) { return <TablaDatos nodo={nodo}/>; }
function TablaBitacora({nodo}) { return <TablaDatos nodo={nodo}/>; }
function ResumenInventario({nodo}) { return <div {...propiedades(nodo)}>{Array.from(nodo.children).map((columna,i) => <div key={i} {...propiedades(columna)}><IndicadorEstado nodo={columna.querySelector('.stat')}/></div>)}</div>; }
function ListaRespaldos({nodo}) { return <section {...propiedades(nodo)}>{hijos(nodo)}</section>; }
let vistaActual;
function Elemento({nodo}) {
  if (nodo.nodeType === Node.TEXT_NODE) return nodo.textContent;
  if (nodo.nodeType !== Node.ELEMENT_NODE || nodo.localName === 'script') return null;
  const etiqueta = nodo.localName;
  if (nodo.classList.contains('password-field')) return <GrupoClave nodo={nodo}/>;
  if (vistaActual === 'alertas' && nodo.getAttribute('aria-label') === 'Estado de las alertas') return <FiltrosAlertas nodo={nodo}/>;
  if (['input','select','textarea'].includes(etiqueta)) return <CampoFormulario nodo={nodo}/>;
  if (etiqueta === 'button') return <BotonAccion nodo={nodo}/>;
  if (etiqueta === 'form') {
    const formularios = {acceso:FormularioAcceso, producto:FormularioProducto, movimientos:FormularioMovimiento, reportes:FormularioReporte, usuario:FormularioUsuario, inventario:FiltrosInventario, alertas:FiltrosAlertas, bitacora:FiltrosBitacora, respaldos:ConfiguracionRespaldo};
    const esPrincipal = !nodo.closest('aside, td') && (vistaActual !== 'respaldos' || nodo.querySelector('#frecuencia'));
    const Componente = esPrincipal ? (formularios[vistaActual] || Formulario) : Formulario;
    return <Componente nodo={nodo}/>;
  }
  if (etiqueta === 'table') {
    const tablas = {inventario:TablaInventario,movimientos:TablaMovimientos,alertas:TablaAlertas,usuarios:TablaUsuarios,bitacora:TablaBitacora};
    const Componente = tablas[vistaActual] || TablaDatos;
    return <Componente nodo={nodo}/>;
  }
  if (nodo.classList.contains('alert')) return <MensajeValidacion nodo={nodo}/>;
  if (nodo.classList.contains('stats')) return <ResumenInventario nodo={nodo}/>;
  if (nodo.classList.contains('stat')) return <IndicadorEstado nodo={nodo}/>;
  if (vistaActual === 'respaldos' && etiqueta === 'section' && nodo.querySelector('h2')?.textContent === 'Respaldos disponibles') return <ListaRespaldos nodo={nodo}/>;
  return React.createElement(etiqueta, propiedades(nodo), ['area','base','br','col','embed','hr','img','link','meta','param','source','track','wbr'].includes(etiqueta) ? undefined : hijos(nodo));
}
function MenuNavegacion({nodo}) { return <aside {...propiedades(nodo)}>{hijos(nodo)}</aside>; }
function Vista({nodo}) { return <main {...propiedades(nodo)}>{hijos(nodo)}</main>; }
function VistaAcceso(p) { return <Vista {...p}/>; }
function VistaInicio(p) { return <Vista {...p}/>; }
function VistaAviso(p) { return <Vista {...p}/>; }
function VistaInventario(p) { return <Vista {...p}/>; }
function VistaProductos(p) { return <Vista {...p}/>; }
function VistaMovimientos(p) { return <Vista {...p}/>; }
function VistaReportes(p) { return <Vista {...p}/>; }
function VistaAlertas(p) { return <Vista {...p}/>; }
function VistaUsuarios(p) { return <Vista {...p}/>; }
function VistaRespaldos(p) { return <Vista {...p}/>; }
function VistaBitacora(p) { return <Vista {...p}/>; }
function LayoutInventario({menu, cabecera, contenido}) {
  const vistas = {acceso:VistaAcceso,inicio:VistaInicio,aviso:VistaAviso,inventario:VistaInventario,producto:VistaProductos,movimientos:VistaMovimientos,reportes:VistaReportes,alertas:VistaAlertas,usuarios:VistaUsuarios,usuario:VistaUsuarios,respaldos:VistaRespaldos,bitacora:VistaBitacora};
  const Componente = vistas[vistaActual] || Vista;
  return <><MenuNavegacion nodo={menu}/><div className="workspace"><Elemento nodo={cabecera}/><Componente nodo={contenido}/></div></>;
}
function LayoutAcceso(props) { return <LayoutInventario {...props}/>; }
function App(props) { return vistaActual === 'acceso' ? <LayoutAcceso {...props}/> : <LayoutInventario {...props}/>; }
const raiz = document.querySelector('.layout');
if (raiz) {
  const copia = raiz.cloneNode(true);
  vistaActual = raiz.dataset.vista;
  const props = {menu:copia.querySelector('.sidebar'),cabecera:copia.querySelector('.topbar'),contenido:copia.querySelector('main')};
  flushSync(() => createRoot(raiz).render(<App {...props}/>));
  raiz.dataset.react = 'activo';
}
