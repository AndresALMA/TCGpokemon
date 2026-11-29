declare namespace JSX {
  interface IntrinsicElements {
    'model-viewer': ModelViewerElement;
  }
}

interface ModelViewerElement extends Partial<HTMLElement> {
  src?: string;
  alt?: string;
  'auto-rotate'?: boolean | string;
  'camera-controls'?: boolean | string;
  'shadow-intensity'?: string;
  ar?: boolean | string;
  style?: string;
  class?: string;
}
