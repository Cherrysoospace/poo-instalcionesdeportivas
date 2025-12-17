export default class Exception extends Error {
  constructor(data) {
    super('Sucedió algo grave')
    if (typeof data === 'object') {
      let msg = ''
      for (let p in data) {
        if (typeof data[p] === 'object') {
          msg += `\n - ${p}: ${JSON.stringify(data[p])}`
        } else {
          msg += `\n - ${p}: ${data[p]}`
        }
      }
      this.data = msg
    } else {
      this.data = data
    }
    this.message = this.data
  }
}
